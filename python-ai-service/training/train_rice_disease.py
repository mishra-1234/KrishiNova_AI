"""CPU-only MobileNetV2 transfer learning pipeline for 8-class rice leaf disease detection."""

import argparse
from collections import Counter
import csv
from datetime import datetime, timezone
import json
from pathlib import Path
import random
import time
from typing import Any

import numpy as np
from PIL import Image
from sklearn.metrics import (
    accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
    precision_score,
    recall_score,
)
import torch
import torch.nn as nn
from torch.utils.data import DataLoader, Dataset
from torchvision import transforms

from app.models.rice_disease_model import (
    EXPECTED_NUM_CLASSES,
    IMAGE_SIZE,
    IMAGENET_MEAN,
    IMAGENET_STD,
    build_mobilenet_v2_classifier,
    load_rice_disease_checkpoint,
    validate_class_mapping,
)
from training.rice_preprocessing import check_memory_guard

BASE_DIR = Path(__file__).resolve().parent.parent
DEFAULT_PROCESSED_DIR = BASE_DIR / "data" / "processed" / "rice_disease"
DEFAULT_ARTIFACTS_DIR = BASE_DIR / "artifacts" / "rice_disease"
DEFAULT_EPOCHS = 5
DEFAULT_BATCH_SIZE = 8
DEFAULT_LEARNING_RATE = 1e-3
DEFAULT_WEIGHT_DECAY = 1e-2
DEFAULT_SEED = 42
DEFAULT_MAX_RSS_MB = 3072.0
MODEL_VERSION = "1.0.0"

DATASET_LIMITATIONS: list[str] = [
    "Trained only on 1,156 images (1,651 total retained after deduplication) from RiceyLeafDisease (Sirajganj & Pabna, Bangladesh, July-October 2023).",
    "Class imbalance exists across the 8 classes (e.g., 82 training images for Narrow Brown Leaf Spot vs. 189 for Leaf Blast); compensated only via inverse-frequency loss weights.",
    "Validation and test splits have small minority-class counts (17-23 images), so per-class metrics carry higher sampling variance.",
    "Images were pre-resized with black letterbox padding to 160x160; real-world field generalization outside similar smartphone framing and geographic/lighting conditions is not established by this dataset alone.",
]


class RiceDiseaseManifestDataset(Dataset):
    """Lazy-loading PyTorch Dataset reading single 160x160 JPEGs from a CSV manifest."""

    def __init__(
        self,
        samples: list[tuple[Path, int]],
        transform: transforms.Compose,
    ) -> None:
        self.samples = samples
        self.transform = transform

    def __len__(self) -> int:
        return len(self.samples)

    def __getitem__(self, index: int) -> tuple[torch.Tensor, int]:
        img_path, label_idx = self.samples[index]
        with Image.open(img_path) as img:
            rgb_img = img.convert("RGB")
            tensor = self.transform(rgb_img)
        return tensor, label_idx


def _set_deterministic_seed(seed: int) -> None:
    random.seed(seed)
    np.random.seed(seed)
    torch.manual_seed(seed)


def _read_manifest_rows(csv_path: Path, project_root: Path) -> list[tuple[Path, str]]:
    if not csv_path.is_file():
        raise FileNotFoundError(f"Manifest CSV not found: {csv_path}")

    rows: list[tuple[Path, str]] = []
    with csv_path.open("r", encoding="utf-8", newline="") as f:
        reader = csv.DictReader(f)
        if reader.fieldnames != ["image_path", "label", "split"]:
            raise ValueError(
                f"Unexpected CSV columns in {csv_path}: {reader.fieldnames}"
            )
        for row in reader:
            img_path = Path(row["image_path"])
            if not img_path.is_absolute():
                img_path = project_root / img_path
            if not img_path.is_file():
                raise FileNotFoundError(f"Referenced image not found: {img_path}")
            rows.append((img_path, row["label"]))
    return rows


def _build_transforms(image_size: tuple[int, int]) -> tuple[transforms.Compose, transforms.Compose]:
    normalize = transforms.Normalize(mean=IMAGENET_MEAN, std=IMAGENET_STD)
    train_tf = transforms.Compose(
        [
            transforms.Resize(image_size),
            transforms.RandomHorizontalFlip(p=0.5),
            transforms.RandomVerticalFlip(p=0.3),
            transforms.ColorJitter(brightness=0.15, contrast=0.15, saturation=0.1),
            transforms.ToTensor(),
            normalize,
        ]
    )
    eval_tf = transforms.Compose(
        [
            transforms.Resize(image_size),
            transforms.ToTensor(),
            normalize,
        ]
    )
    return train_tf, eval_tf


def _compute_classification_metrics(
    y_true: list[int],
    y_pred: list[int],
    idx_to_class: dict[int, str],
) -> dict[str, Any]:
    num_classes = len(idx_to_class)
    label_indices = list(range(num_classes))
    class_names = [idx_to_class[i] for i in label_indices]

    report = classification_report(
        y_true,
        y_pred,
        labels=label_indices,
        target_names=class_names,
        output_dict=True,
        zero_division=0,
    )
    cm = confusion_matrix(y_true, y_pred, labels=label_indices)

    per_class = {
        name: {
            "precision": round(float(report[name]["precision"]), 4),
            "recall": round(float(report[name]["recall"]), 4),
            "f1_score": round(float(report[name]["f1-score"]), 4),
            "support": int(report[name]["support"]),
        }
        for name in class_names
    }

    return {
        "accuracy": round(float(accuracy_score(y_true, y_pred)), 4),
        "macro_precision": round(
            float(precision_score(y_true, y_pred, average="macro", zero_division=0)), 4
        ),
        "macro_recall": round(
            float(recall_score(y_true, y_pred, average="macro", zero_division=0)), 4
        ),
        "macro_f1": round(
            float(f1_score(y_true, y_pred, average="macro", zero_division=0)), 4
        ),
        "weighted_precision": round(
            float(precision_score(y_true, y_pred, average="weighted", zero_division=0)),
            4,
        ),
        "weighted_recall": round(
            float(recall_score(y_true, y_pred, average="weighted", zero_division=0)), 4
        ),
        "weighted_f1": round(
            float(f1_score(y_true, y_pred, average="weighted", zero_division=0)), 4
        ),
        "labels": class_names,
        "confusion_matrix": cm.tolist(),
        "per_class_metrics": per_class,
    }


def _evaluate_loader(
    model: nn.Module,
    loader: DataLoader,
    criterion: nn.Module,
    idx_to_class: dict[int, str],
    device: torch.device,
    max_rss_mb: float,
) -> tuple[float, dict[str, Any], float]:
    model.eval()
    total_loss = 0.0
    total_samples = 0
    y_true: list[int] = []
    y_pred: list[int] = []
    peak_mb = 0.0

    with torch.inference_mode():
        for batch_idx, (images, labels) in enumerate(loader, start=1):
            images = images.to(device)
            labels = labels.to(device)
            logits = model(images)
            loss = criterion(logits, labels)

            batch_size = labels.size(0)
            total_loss += float(loss.item()) * batch_size
            total_samples += batch_size

            preds = torch.argmax(logits, dim=1)
            y_true.extend(labels.cpu().tolist())
            y_pred.extend(preds.cpu().tolist())

            if batch_idx % 10 == 0 or batch_idx == len(loader):
                _, current_peak = check_memory_guard(max_rss_mb)
                peak_mb = max(peak_mb, current_peak)

    avg_loss = round(total_loss / max(1, total_samples), 4)
    metrics = _compute_classification_metrics(y_true, y_pred, idx_to_class)
    return avg_loss, metrics, peak_mb


def train_rice_disease_model(
    processed_dir: Path = DEFAULT_PROCESSED_DIR,
    artifacts_dir: Path = DEFAULT_ARTIFACTS_DIR,
    project_root: Path = BASE_DIR,
    epochs: int = DEFAULT_EPOCHS,
    batch_size: int = DEFAULT_BATCH_SIZE,
    learning_rate: float = DEFAULT_LEARNING_RATE,
    weight_decay: float = DEFAULT_WEIGHT_DECAY,
    seed: int = DEFAULT_SEED,
    max_rss_mb: float = DEFAULT_MAX_RSS_MB,
) -> dict[str, Any]:
    """Train MobileNetV2 head on CPU, select best validation checkpoint, and evaluate test once."""
    if epochs < 1:
        raise ValueError(f"epochs must be >= 1, got {epochs}")
    if batch_size < 1:
        raise ValueError(f"batch_size must be >= 1, got {batch_size}")

    _set_deterministic_seed(seed)
    device = torch.device("cpu")
    start_time = time.perf_counter()

    train_rows = _read_manifest_rows(processed_dir / "train.csv", project_root)
    val_rows = _read_manifest_rows(processed_dir / "validation.csv", project_root)
    test_rows = _read_manifest_rows(processed_dir / "test.csv", project_root)

    train_classes = sorted({label for _, label in train_rows})
    val_classes = sorted({label for _, label in val_rows})
    test_classes = sorted({label for _, label in test_rows})
    if len(train_classes) != EXPECTED_NUM_CLASSES:
        raise ValueError(
            f"Expected {EXPECTED_NUM_CLASSES} classes in train.csv, got {train_classes}"
        )
    if val_classes != train_classes or test_classes != train_classes:
        raise ValueError("Train, validation, and test manifests must share identical classes.")

    class_to_idx = {cls_name: idx for idx, cls_name in enumerate(train_classes)}
    idx_to_class = validate_class_mapping(class_to_idx, EXPECTED_NUM_CLASSES)

    train_samples = [(p, class_to_idx[lbl]) for p, lbl in train_rows]
    val_samples = [(p, class_to_idx[lbl]) for p, lbl in val_rows]
    test_samples = [(p, class_to_idx[lbl]) for p, lbl in test_rows]

    train_tf, eval_tf = _build_transforms(IMAGE_SIZE)
    train_ds = RiceDiseaseManifestDataset(train_samples, transform=train_tf)
    val_ds = RiceDiseaseManifestDataset(val_samples, transform=eval_tf)
    test_ds = RiceDiseaseManifestDataset(test_samples, transform=eval_tf)

    generator = torch.Generator().manual_seed(seed)
    train_loader = DataLoader(
        train_ds,
        batch_size=batch_size,
        shuffle=True,
        num_workers=0,
        pin_memory=False,
        generator=generator,
    )
    val_loader = DataLoader(
        val_ds,
        batch_size=batch_size,
        shuffle=False,
        num_workers=0,
        pin_memory=False,
    )
    test_loader = DataLoader(
        test_ds,
        batch_size=batch_size,
        shuffle=False,
        num_workers=0,
        pin_memory=False,
    )

    # Compute inverse-frequency class weights strictly from training split only.
    train_counts = Counter(idx for _, idx in train_samples)
    total_train = len(train_samples)
    weights_tensor = torch.tensor(
        [total_train / (EXPECTED_NUM_CLASSES * train_counts[i]) for i in range(EXPECTED_NUM_CLASSES)],
        dtype=torch.float32,
        device=device,
    )
    criterion = nn.CrossEntropyLoss(weight=weights_tensor)

    # Load official ImageNet pretrained MobileNetV2 and freeze feature extractor.
    model = build_mobilenet_v2_classifier(
        num_classes=EXPECTED_NUM_CLASSES,
        pretrained=True,
        dropout=0.2,
    )
    for param in model.features.parameters():
        param.requires_grad = False
    for param in model.classifier.parameters():
        param.requires_grad = True
    model.to(device)

    trainable_params = [p for p in model.parameters() if p.requires_grad]
    optimizer = torch.optim.AdamW(
        trainable_params, lr=learning_rate, weight_decay=weight_decay
    )
    scheduler = torch.optim.lr_scheduler.CosineAnnealingLR(
        optimizer, T_max=epochs, eta_min=1e-5
    )

    checkpoints_dir = artifacts_dir / "checkpoints"
    artifacts_dir.mkdir(parents=True, exist_ok=True)
    checkpoints_dir.mkdir(parents=True, exist_ok=True)
    best_checkpoint_path = artifacts_dir / "best_model.pt"
    class_mapping_path = artifacts_dir / "class_mapping.json"

    class_mapping_payload = {
        "num_classes": EXPECTED_NUM_CLASSES,
        "classes": train_classes,
        "class_to_idx": class_to_idx,
        "idx_to_class": {str(k): v for k, v in idx_to_class.items()},
    }
    class_mapping_path.write_text(
        json.dumps(class_mapping_payload, indent=2), encoding="utf-8"
    )

    history: list[dict[str, Any]] = []
    best_score: tuple[float, float, float] | None = None
    best_epoch = 0
    peak_rss_mb = 0.0

    for epoch in range(1, epochs + 1):
        epoch_start = time.perf_counter()
        # Keep frozen backbone in eval mode so pretrained BatchNorm running stats stay stable at batch_size=8.
        model.features.eval()
        model.classifier.train()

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
        current_lr = round(float(optimizer.param_groups[0]["lr"]), 6)

        val_loss, val_metrics, val_peak = _evaluate_loader(
            model, val_loader, criterion, idx_to_class, device, max_rss_mb
        )
        peak_rss_mb = max(peak_rss_mb, val_peak)
        scheduler.step()

        epoch_duration = round(time.perf_counter() - epoch_start, 2)
        epoch_record = {
            "epoch": epoch,
            "learning_rate": current_lr,
            "train_loss": train_loss,
            "val_loss": val_loss,
            "val_accuracy": val_metrics["accuracy"],
            "val_macro_precision": val_metrics["macro_precision"],
            "val_macro_recall": val_metrics["macro_recall"],
            "val_macro_f1": val_metrics["macro_f1"],
            "val_weighted_f1": val_metrics["weighted_f1"],
            "epoch_duration_sec": epoch_duration,
        }
        history.append(epoch_record)

        ckpt_payload = {
            "epoch": epoch,
            "model_architecture": "mobilenet_v2",
            "pretrained_weights": "MobileNet_V2_Weights.IMAGENET1K_V1",
            "model_version": MODEL_VERSION,
            "image_size": list(IMAGE_SIZE),
            "class_to_idx": class_to_idx,
            "val_loss": val_loss,
            "val_accuracy": val_metrics["accuracy"],
            "val_macro_f1": val_metrics["macro_f1"],
            "model_state_dict": model.state_dict(),
        }
        epoch_ckpt_path = checkpoints_dir / f"epoch_{epoch:02d}.pt"
        torch.save(ckpt_payload, epoch_ckpt_path)

        score = (
            val_metrics["macro_f1"],
            val_metrics["accuracy"],
            -val_loss,
        )
        if best_score is None or score > best_score:
            best_score = score
            best_epoch = epoch
            torch.save(ckpt_payload, best_checkpoint_path)

        print(
            f"Epoch {epoch}/{epochs} | train_loss={train_loss:.4f} | "
            f"val_loss={val_loss:.4f} | val_acc={val_metrics['accuracy']:.4f} | "
            f"val_macro_f1={val_metrics['macro_f1']:.4f} | time={epoch_duration:.1f}s",
            flush=True,
        )

    # Load the selected best checkpoint and evaluate the held-out test split exactly once.
    best_model, _, _, _ = load_rice_disease_checkpoint(
        best_checkpoint_path, class_mapping_path
    )
    test_loss, test_metrics, test_peak = _evaluate_loader(
        best_model, test_loader, criterion, idx_to_class, device, max_rss_mb
    )
    peak_rss_mb = round(max(peak_rss_mb, test_peak), 2)
    total_duration_sec = round(time.perf_counter() - start_time, 2)

    trained_at = datetime.now(timezone.utc).isoformat()

    history_payload = {
        "best_epoch": best_epoch,
        "epochs": history,
    }
    (artifacts_dir / "training_history.json").write_text(
        json.dumps(history_payload, indent=2), encoding="utf-8"
    )

    confusion_payload = {
        "split": "test",
        "best_epoch": best_epoch,
        "labels": test_metrics["labels"],
        "confusion_matrix": test_metrics["confusion_matrix"],
    }
    (artifacts_dir / "confusion_matrix.json").write_text(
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
    (artifacts_dir / "evaluation_metrics.json").write_text(
        json.dumps(eval_payload, indent=2), encoding="utf-8"
    )

    metadata_payload = {
        "model_name": "KrishiNova Rice Leaf Disease MobileNetV2",
        "model_architecture": "mobilenet_v2",
        "pretrained_weights": "MobileNet_V2_Weights.IMAGENET1K_V1",
        "model_version": MODEL_VERSION,
        "trained_at": trained_at,
        "device": "cpu",
        "cuda_used": False,
        "training_stage": "head_only_frozen_backbone",
        "best_epoch": best_epoch,
        "training_duration_sec": total_duration_sec,
        "peak_memory_mb": peak_rss_mb,
        "hyperparameters": {
            "image_size": list(IMAGE_SIZE),
            "batch_size": batch_size,
            "num_workers": 0,
            "pin_memory": False,
            "epochs": epochs,
            "optimizer": "AdamW",
            "learning_rate": learning_rate,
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
            "classes": train_classes,
        },
        "limitations": DATASET_LIMITATIONS,
    }
    (artifacts_dir / "model_metadata.json").write_text(
        json.dumps(metadata_payload, indent=2), encoding="utf-8"
    )

    return {
        "best_epoch": best_epoch,
        "training_duration_sec": total_duration_sec,
        "peak_memory_mb": peak_rss_mb,
        "history": history,
        "test_metrics": eval_payload,
        "artifacts_dir": str(artifacts_dir),
    }


def _build_arg_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Train MobileNetV2 head on CPU for 8-class rice leaf disease classification."
    )
    parser.add_argument("--processed-dir", type=Path, default=DEFAULT_PROCESSED_DIR)
    parser.add_argument("--artifacts-dir", type=Path, default=DEFAULT_ARTIFACTS_DIR)
    parser.add_argument("--epochs", type=int, default=DEFAULT_EPOCHS)
    parser.add_argument("--batch-size", type=int, default=DEFAULT_BATCH_SIZE)
    parser.add_argument("--lr", type=float, default=DEFAULT_LEARNING_RATE)
    parser.add_argument("--seed", type=int, default=DEFAULT_SEED)
    parser.add_argument("--max-rss-mb", type=float, default=DEFAULT_MAX_RSS_MB)
    return parser


def main() -> None:
    args = _build_arg_parser().parse_args()
    result = train_rice_disease_model(
        processed_dir=args.processed_dir,
        artifacts_dir=args.artifacts_dir,
        epochs=args.epochs,
        batch_size=args.batch_size,
        learning_rate=args.lr,
        seed=args.seed,
        max_rss_mb=args.max_rss_mb,
    )
    tm = result["test_metrics"]
    print(f"Training completed in {result['training_duration_sec']}s | Peak RSS: {result['peak_memory_mb']} MiB")
    print(f"Best epoch (by val macro-F1): {result['best_epoch']}")
    print(
        f"Test Accuracy: {tm['accuracy']:.4f} | Macro-F1: {tm['macro_f1']:.4f} | "
        f"Weighted-F1: {tm['weighted_f1']:.4f} | Test Loss: {tm['test_loss']:.4f}"
    )


if __name__ == "__main__":
    main()
