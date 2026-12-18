"""Controlled CPU-only fine-tuning of the MobileNetV2 rice disease baseline."""

import argparse
from collections import Counter
from datetime import datetime, timezone
import json
from pathlib import Path
import time
from typing import Any

import torch
import torch.nn as nn
from torch.utils.data import DataLoader

from app.models.rice_disease_model import (
    EXPECTED_NUM_CLASSES,
    IMAGE_SIZE,
    load_rice_disease_checkpoint,
)
from training.rice_preprocessing import check_memory_guard
from training.train_rice_disease import (
    DATASET_LIMITATIONS,
    RiceDiseaseManifestDataset,
    _build_transforms,
    _evaluate_loader,
    _read_manifest_rows,
    _set_deterministic_seed,
)

BASE_DIR = Path(__file__).resolve().parent.parent
DEFAULT_PROCESSED_DIR = BASE_DIR / "data" / "processed" / "rice_disease"
DEFAULT_BASELINE_DIR = BASE_DIR / "artifacts" / "rice_disease"
DEFAULT_FINETUNE_DIR = BASE_DIR / "artifacts" / "rice_disease_finetuning"

DEFAULT_UNFREEZE_FROM_BLOCK = 17  # Unfreeze final 2 feature blocks: features[17] and features[18]
DEFAULT_MAX_EPOCHS = 5
DEFAULT_PATIENCE = 2
DEFAULT_BATCH_SIZE = 8
DEFAULT_BACKBONE_LR = 1e-5
DEFAULT_CLASSIFIER_LR = 1e-4
DEFAULT_WEIGHT_DECAY = 1e-2
DEFAULT_SEED = 42
DEFAULT_MAX_RSS_MB = 3072.0
FINETUNED_MODEL_VERSION = "1.1.0-finetuned"


def configure_finetuning_layers(
    model: nn.Module,
    unfreeze_from_block: int = DEFAULT_UNFREEZE_FROM_BLOCK,
) -> dict[str, Any]:
    """Freeze features[0:unfreeze_from_block] and unfreeze final feature blocks + classifier."""
    num_blocks = len(model.features)
    if not 0 <= unfreeze_from_block < num_blocks:
        raise ValueError(
            f"unfreeze_from_block must be in [0, {num_blocks - 1}], got {unfreeze_from_block}"
        )

    for idx, block in enumerate(model.features):
        trainable = idx >= unfreeze_from_block
        for param in block.parameters():
            param.requires_grad = trainable

    for param in model.classifier.parameters():
        param.requires_grad = True

    frozen_params = sum(p.numel() for p in model.parameters() if not p.requires_grad)
    backbone_trainable_params = sum(
        p.numel() for p in model.features[unfreeze_from_block:].parameters() if p.requires_grad
    )
    classifier_trainable_params = sum(
        p.numel() for p in model.classifier.parameters() if p.requires_grad
    )
    return {
        "total_feature_blocks": num_blocks,
        "frozen_feature_blocks": list(range(0, unfreeze_from_block)),
        "unfrozen_feature_blocks": list(range(unfreeze_from_block, num_blocks)),
        "frozen_params": int(frozen_params),
        "backbone_trainable_params": int(backbone_trainable_params),
        "classifier_trainable_params": int(classifier_trainable_params),
    }


def _set_finetuning_train_modes(model: nn.Module, unfreeze_from_block: int) -> None:
    """Keep frozen layers and small-batch BatchNorm layers in eval mode for stability."""
    model.features[:unfreeze_from_block].eval()
    model.features[unfreeze_from_block:].train()
    for module in model.features[unfreeze_from_block:].modules():
        if isinstance(module, nn.BatchNorm2d):
            module.eval()
    model.classifier.train()


def finetune_rice_disease_model(
    processed_dir: Path = DEFAULT_PROCESSED_DIR,
    baseline_dir: Path = DEFAULT_BASELINE_DIR,
    finetune_dir: Path = DEFAULT_FINETUNE_DIR,
    project_root: Path = BASE_DIR,
    unfreeze_from_block: int = DEFAULT_UNFREEZE_FROM_BLOCK,
    max_epochs: int = DEFAULT_MAX_EPOCHS,
    patience: int = DEFAULT_PATIENCE,
    batch_size: int = DEFAULT_BATCH_SIZE,
    backbone_lr: float = DEFAULT_BACKBONE_LR,
    classifier_lr: float = DEFAULT_CLASSIFIER_LR,
    weight_decay: float = DEFAULT_WEIGHT_DECAY,
    seed: int = DEFAULT_SEED,
    max_rss_mb: float = DEFAULT_MAX_RSS_MB,
) -> dict[str, Any]:
    """Fine-tune final MobileNetV2 blocks from the baseline checkpoint on CPU."""
    if finetune_dir.resolve() == baseline_dir.resolve():
        raise ValueError("finetune_dir must be separate from baseline_dir.")
    if not 1 <= max_epochs <= 5:
        raise ValueError(f"max_epochs must be in [1, 5], got {max_epochs}")

    baseline_ckpt_path = baseline_dir / "best_model.pt"
    baseline_mapping_path = baseline_dir / "class_mapping.json"
    baseline_eval_path = baseline_dir / "evaluation_metrics.json"
    baseline_history_path = baseline_dir / "training_history.json"

    for required in (
        baseline_ckpt_path,
        baseline_mapping_path,
        baseline_eval_path,
        baseline_history_path,
    ):
        if not required.is_file():
            raise FileNotFoundError(f"Required baseline artifact missing: {required}")

    baseline_eval = json.loads(baseline_eval_path.read_text(encoding="utf-8"))
    baseline_history = json.loads(baseline_history_path.read_text(encoding="utf-8"))
    baseline_best_ep = int(baseline_history["best_epoch"])
    baseline_best_val = next(
        ep for ep in baseline_history["epochs"] if ep["epoch"] == baseline_best_ep
    )
    baseline_val_macro_f1 = float(baseline_best_val["val_macro_f1"])
    baseline_val_accuracy = float(baseline_best_val["val_accuracy"])

    _set_deterministic_seed(seed)
    device = torch.device("cpu")
    start_time = time.perf_counter()

    model, class_to_idx, idx_to_class, _ = load_rice_disease_checkpoint(
        baseline_ckpt_path, baseline_mapping_path
    )
    model.to(device)
    layer_summary = configure_finetuning_layers(
        model, unfreeze_from_block=unfreeze_from_block
    )

    train_rows = _read_manifest_rows(processed_dir / "train.csv", project_root)
    val_rows = _read_manifest_rows(processed_dir / "validation.csv", project_root)
    test_rows = _read_manifest_rows(processed_dir / "test.csv", project_root)

    train_samples = [(p, class_to_idx[lbl]) for p, lbl in train_rows]
    val_samples = [(p, class_to_idx[lbl]) for p, lbl in val_rows]
    test_samples = [(p, class_to_idx[lbl]) for p, lbl in test_rows]

    train_tf, eval_tf = _build_transforms(IMAGE_SIZE)
    generator = torch.Generator().manual_seed(seed)
    train_loader = DataLoader(
        RiceDiseaseManifestDataset(train_samples, transform=train_tf),
        batch_size=batch_size,
        shuffle=True,
        num_workers=0,
        pin_memory=False,
        generator=generator,
    )
    val_loader = DataLoader(
        RiceDiseaseManifestDataset(val_samples, transform=eval_tf),
        batch_size=batch_size,
        shuffle=False,
        num_workers=0,
        pin_memory=False,
    )
    test_loader = DataLoader(
        RiceDiseaseManifestDataset(test_samples, transform=eval_tf),
        batch_size=batch_size,
        shuffle=False,
        num_workers=0,
        pin_memory=False,
    )

    train_counts = Counter(idx for _, idx in train_samples)
    total_train = len(train_samples)
    weights_tensor = torch.tensor(
        [
            total_train / (EXPECTED_NUM_CLASSES * train_counts[i])
            for i in range(EXPECTED_NUM_CLASSES)
        ],
        dtype=torch.float32,
        device=device,
    )
    criterion = nn.CrossEntropyLoss(weight=weights_tensor)

    backbone_params = [
        p for p in model.features[unfreeze_from_block:].parameters() if p.requires_grad
    ]
    classifier_params = [p for p in model.classifier.parameters() if p.requires_grad]

    optimizer = torch.optim.AdamW(
        [
            {"params": backbone_params, "lr": backbone_lr},
            {"params": classifier_params, "lr": classifier_lr},
        ],
        weight_decay=weight_decay,
    )
    scheduler = torch.optim.lr_scheduler.CosineAnnealingLR(
        optimizer, T_max=max_epochs, eta_min=1e-6
    )

    finetune_dir.mkdir(parents=True, exist_ok=True)
    checkpoints_dir = finetune_dir / "checkpoints"
    checkpoints_dir.mkdir(parents=True, exist_ok=True)
    best_finetuned_path = finetune_dir / "best_finetuned_model.pt"
    class_mapping_out = finetune_dir / "class_mapping.json"
    class_mapping_out.write_text(
        baseline_mapping_path.read_text(encoding="utf-8"), encoding="utf-8"
    )

    history: list[dict[str, Any]] = []
    best_val_score: tuple[float, float, float] | None = None
    best_epoch = 0
    best_val_macro_f1 = -1.0
    epochs_without_improvement = 0
    early_stopped = False
    peak_rss_mb = 0.0

    for epoch in range(1, max_epochs + 1):
        epoch_start = time.perf_counter()
        _set_finetuning_train_modes(model, unfreeze_from_block=unfreeze_from_block)

        running_train_loss = 0.0
        seen_train = 0
        for batch_idx, (images, labels) in enumerate(train_loader, start=1):
            images = images.to(device)
            labels = labels.to(device)

            optimizer.zero_grad(set_to_none=True)
            logits = model(images)
            loss = criterion(logits, labels)
            loss.backward()
            optimizer.step()

            b_size = labels.size(0)
            running_train_loss += float(loss.item()) * b_size
            seen_train += b_size

            if batch_idx % 20 == 0 or batch_idx == len(train_loader):
                _, current_peak = check_memory_guard(max_rss_mb)
                peak_rss_mb = max(peak_rss_mb, current_peak)

        train_loss = round(running_train_loss / max(1, seen_train), 4)
        cur_backbone_lr = round(float(optimizer.param_groups[0]["lr"]), 8)
        cur_classifier_lr = round(float(optimizer.param_groups[1]["lr"]), 8)

        val_loss, val_metrics, val_peak = _evaluate_loader(
            model, val_loader, criterion, idx_to_class, device, max_rss_mb
        )
        peak_rss_mb = max(peak_rss_mb, val_peak)
        scheduler.step()

        epoch_duration = round(time.perf_counter() - epoch_start, 2)
        val_macro_f1 = float(val_metrics["macro_f1"])

        epoch_record = {
            "epoch": epoch,
            "backbone_lr": cur_backbone_lr,
            "classifier_lr": cur_classifier_lr,
            "train_loss": train_loss,
            "val_loss": val_loss,
            "val_accuracy": val_metrics["accuracy"],
            "val_macro_precision": val_metrics["macro_precision"],
            "val_macro_recall": val_metrics["macro_recall"],
            "val_macro_f1": val_macro_f1,
            "val_weighted_f1": val_metrics["weighted_f1"],
            "epoch_duration_sec": epoch_duration,
        }
        history.append(epoch_record)

        ckpt_payload = {
            "epoch": epoch,
            "model_architecture": "mobilenet_v2",
            "pretrained_weights": "MobileNet_V2_Weights.IMAGENET1K_V1",
            "model_version": FINETUNED_MODEL_VERSION,
            "initialized_from": str(baseline_ckpt_path),
            "unfrozen_feature_blocks": layer_summary["unfrozen_feature_blocks"],
            "image_size": list(IMAGE_SIZE),
            "class_to_idx": class_to_idx,
            "val_loss": val_loss,
            "val_accuracy": val_metrics["accuracy"],
            "val_macro_f1": val_macro_f1,
            "model_state_dict": model.state_dict(),
        }
        torch.save(ckpt_payload, checkpoints_dir / f"finetune_epoch_{epoch:02d}.pt")

        score = (val_macro_f1, float(val_metrics["accuracy"]), -val_loss)
        if best_val_score is None or score > best_val_score:
            best_val_score = score
            best_epoch = epoch
            best_val_macro_f1 = val_macro_f1
            epochs_without_improvement = 0
            torch.save(ckpt_payload, best_finetuned_path)
        else:
            epochs_without_improvement += 1

        print(
            f"Fine-tune Epoch {epoch}/{max_epochs} | train_loss={train_loss:.4f} | "
            f"val_loss={val_loss:.4f} | val_acc={val_metrics['accuracy']:.4f} | "
            f"val_macro_f1={val_macro_f1:.4f} | time={epoch_duration:.1f}s",
            flush=True,
        )

        if epochs_without_improvement >= patience:
            early_stopped = True
            print(
                f"Early stopping triggered at epoch {epoch} "
                f"(no val macro-F1 improvement for {patience} consecutive epochs).",
                flush=True,
            )
            break

    # Load selected best fine-tuned checkpoint and evaluate held-out test split exactly once.
    best_ft_model, _, _, _ = load_rice_disease_checkpoint(
        best_finetuned_path, class_mapping_out
    )
    test_loss, test_metrics, test_peak = _evaluate_loader(
        best_ft_model, test_loader, criterion, idx_to_class, device, max_rss_mb
    )
    peak_rss_mb = round(max(peak_rss_mb, test_peak), 2)
    total_duration_sec = round(time.perf_counter() - start_time, 2)

    improved_over_baseline_val = best_val_macro_f1 > baseline_val_macro_f1
    preferred_model = "finetuned" if improved_over_baseline_val else "baseline"

    best_ft_val_record = next(ep for ep in history if ep["epoch"] == best_epoch)

    history_payload = {
        "best_epoch": best_epoch,
        "early_stopped": early_stopped,
        "patience": patience,
        "baseline_val_macro_f1": baseline_val_macro_f1,
        "epochs": history,
    }
    (finetune_dir / "training_history.json").write_text(
        json.dumps(history_payload, indent=2), encoding="utf-8"
    )

    confusion_payload = {
        "split": "test",
        "best_epoch": best_epoch,
        "labels": test_metrics["labels"],
        "confusion_matrix": test_metrics["confusion_matrix"],
    }
    (finetune_dir / "confusion_matrix.json").write_text(
        json.dumps(confusion_payload, indent=2), encoding="utf-8"
    )

    eval_payload = {
        "evaluated_split": "test",
        "best_epoch": best_epoch,
        "test_loss": test_loss,
        "accuracy": test_metrics["accuracy"],
        "macro_precision": test_metrics["macro_precision"],
        "macro_recall": test_metrics["macro_recall"],
        "macro_f1": test_metrics["macro_f1"],
        "weighted_precision": test_metrics["weighted_precision"],
        "weighted_recall": test_metrics["weighted_recall"],
        "weighted_f1": test_metrics["weighted_f1"],
        "per_class_metrics": test_metrics["per_class_metrics"],
        "confusion_matrix_labels": test_metrics["labels"],
        "confusion_matrix": test_metrics["confusion_matrix"],
    }
    (finetune_dir / "evaluation_metrics.json").write_text(
        json.dumps(eval_payload, indent=2), encoding="utf-8"
    )

    comparison_payload = {
        "preferred_model": preferred_model,
        "selection_criterion": "validation_macro_f1",
        "improved_over_baseline_validation": improved_over_baseline_val,
        "validation": {
            "baseline_best_epoch": baseline_best_ep,
            "baseline_val_accuracy": baseline_val_accuracy,
            "baseline_val_macro_f1": baseline_val_macro_f1,
            "baseline_val_loss": float(baseline_best_val["val_loss"]),
            "finetuned_best_epoch": best_epoch,
            "finetuned_val_accuracy": best_ft_val_record["val_accuracy"],
            "finetuned_val_macro_f1": best_ft_val_record["val_macro_f1"],
            "finetuned_val_loss": best_ft_val_record["val_loss"],
            "val_macro_f1_delta": round(
                best_ft_val_record["val_macro_f1"] - baseline_val_macro_f1, 4
            ),
        },
        "test": {
            "test_samples": len(test_samples),
            "baseline": {
                "accuracy": baseline_eval["accuracy"],
                "macro_precision": baseline_eval["macro_precision"],
                "macro_recall": baseline_eval["macro_recall"],
                "macro_f1": baseline_eval["macro_f1"],
                "weighted_f1": baseline_eval["weighted_f1"],
                "test_loss": baseline_eval["test_loss"],
            },
            "finetuned": {
                "accuracy": eval_payload["accuracy"],
                "macro_precision": eval_payload["macro_precision"],
                "macro_recall": eval_payload["macro_recall"],
                "macro_f1": eval_payload["macro_f1"],
                "weighted_f1": eval_payload["weighted_f1"],
                "test_loss": eval_payload["test_loss"],
            },
            "deltas": {
                "accuracy_delta": round(
                    eval_payload["accuracy"] - baseline_eval["accuracy"], 4
                ),
                "macro_f1_delta": round(
                    eval_payload["macro_f1"] - baseline_eval["macro_f1"], 4
                ),
                "weighted_f1_delta": round(
                    eval_payload["weighted_f1"] - baseline_eval["weighted_f1"], 4
                ),
                "test_loss_delta": round(
                    eval_payload["test_loss"] - baseline_eval["test_loss"], 4
                ),
            },
        },
    }
    (finetune_dir / "baseline_vs_finetuned_comparison.json").write_text(
        json.dumps(comparison_payload, indent=2), encoding="utf-8"
    )

    metadata_payload = {
        "model_name": "KrishiNova Rice Leaf Disease MobileNetV2 (Controlled Fine-Tuning)",
        "model_architecture": "mobilenet_v2",
        "pretrained_weights": "MobileNet_V2_Weights.IMAGENET1K_V1",
        "model_version": FINETUNED_MODEL_VERSION,
        "initialized_from": str(baseline_ckpt_path),
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "device": "cpu",
        "cuda_used": False,
        "training_stage": "controlled_partial_finetuning",
        "best_epoch": best_epoch,
        "early_stopped": early_stopped,
        "preferred_model": preferred_model,
        "training_duration_sec": total_duration_sec,
        "peak_memory_mb": peak_rss_mb,
        "layer_freezing": layer_summary,
        "hyperparameters": {
            "image_size": list(IMAGE_SIZE),
            "batch_size": batch_size,
            "num_workers": 0,
            "pin_memory": False,
            "max_epochs": max_epochs,
            "patience": patience,
            "optimizer": "AdamW",
            "backbone_lr": backbone_lr,
            "classifier_lr": classifier_lr,
            "weight_decay": weight_decay,
            "scheduler": "CosineAnnealingLR",
            "seed": seed,
            "class_weighted_loss": True,
        },
        "dataset": {
            "name": "RiceyLeafDisease",
            "doi": "10.17632/t46kkgh2yw.1",
            "license": "CC BY 4.0",
            "train_samples": len(train_samples),
            "validation_samples": len(val_samples),
            "test_samples": len(test_samples),
            "num_classes": EXPECTED_NUM_CLASSES,
            "classes": sorted(class_to_idx.keys()),
        },
        "limitations": DATASET_LIMITATIONS,
    }
    (finetune_dir / "model_metadata.json").write_text(
        json.dumps(metadata_payload, indent=2), encoding="utf-8"
    )

    return {
        "best_epoch": best_epoch,
        "early_stopped": early_stopped,
        "preferred_model": preferred_model,
        "training_duration_sec": total_duration_sec,
        "peak_memory_mb": peak_rss_mb,
        "history": history,
        "comparison": comparison_payload,
        "test_metrics": eval_payload,
    }


def _build_arg_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Controlled CPU-only fine-tuning of Rice Leaf Disease MobileNetV2."
    )
    parser.add_argument("--processed-dir", type=Path, default=DEFAULT_PROCESSED_DIR)
    parser.add_argument("--baseline-dir", type=Path, default=DEFAULT_BASELINE_DIR)
    parser.add_argument("--finetune-dir", type=Path, default=DEFAULT_FINETUNE_DIR)
    parser.add_argument(
        "--unfreeze-from-block", type=int, default=DEFAULT_UNFREEZE_FROM_BLOCK
    )
    parser.add_argument("--max-epochs", type=int, default=DEFAULT_MAX_EPOCHS)
    parser.add_argument("--patience", type=int, default=DEFAULT_PATIENCE)
    parser.add_argument("--batch-size", type=int, default=DEFAULT_BATCH_SIZE)
    parser.add_argument("--backbone-lr", type=float, default=DEFAULT_BACKBONE_LR)
    parser.add_argument("--classifier-lr", type=float, default=DEFAULT_CLASSIFIER_LR)
    parser.add_argument("--seed", type=int, default=DEFAULT_SEED)
    parser.add_argument("--max-rss-mb", type=float, default=DEFAULT_MAX_RSS_MB)
    return parser


def main() -> None:
    args = _build_arg_parser().parse_args()
    result = finetune_rice_disease_model(
        processed_dir=args.processed_dir,
        baseline_dir=args.baseline_dir,
        finetune_dir=args.finetune_dir,
        unfreeze_from_block=args.unfreeze_from_block,
        max_epochs=args.max_epochs,
        patience=args.patience,
        batch_size=args.batch_size,
        backbone_lr=args.backbone_lr,
        classifier_lr=args.classifier_lr,
        seed=args.seed,
        max_rss_mb=args.max_rss_mb,
    )
    cmp_test = result["comparison"]["test"]
    print(
        f"Fine-tuning finished in {result['training_duration_sec']}s | "
        f"Peak RSS: {result['peak_memory_mb']} MiB | "
        f"Preferred model: {result['preferred_model']}"
    )
    print(
        f"Test Accuracy: {cmp_test['baseline']['accuracy']:.4f} -> {cmp_test['finetuned']['accuracy']:.4f} "
        f"(delta {cmp_test['deltas']['accuracy_delta']:+.4f})"
    )
    print(
        f"Test Macro-F1: {cmp_test['baseline']['macro_f1']:.4f} -> {cmp_test['finetuned']['macro_f1']:.4f} "
        f"(delta {cmp_test['deltas']['macro_f1_delta']:+.4f})"
    )


if __name__ == "__main__":
    main()
