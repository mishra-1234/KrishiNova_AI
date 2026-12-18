"""Tests for controlled MobileNetV2 fine-tuning checkpoints, inference, and baseline preservation."""

import json
from pathlib import Path

import pytest
import torch

from app.models.rice_disease_model import (
    EXPECTED_NUM_CLASSES,
    InvalidImageError,
    build_mobilenet_v2_classifier,
    load_rice_disease_checkpoint,
    predict_rice_disease_from_image,
)
from training.finetune_rice_disease import configure_finetuning_layers

BASELINE_DIR = Path("artifacts/rice_disease")
FINETUNE_DIR = Path("artifacts/rice_disease_finetuning")
BEST_BASELINE_CKPT = BASELINE_DIR / "best_model.pt"
BEST_FINETUNED_CKPT = FINETUNE_DIR / "best_finetuned_model.pt"
FINETUNED_MAPPING = FINETUNE_DIR / "class_mapping.json"
COMPARISON_JSON = FINETUNE_DIR / "baseline_vs_finetuned_comparison.json"


def test_configure_finetuning_layers_freezes_early_blocks_only() -> None:
    """Verify features[0:17] stay frozen while features[17:] and classifier are trainable."""
    model = build_mobilenet_v2_classifier(num_classes=EXPECTED_NUM_CLASSES, pretrained=False)
    for p in model.parameters():
        p.requires_grad = False

    summary = configure_finetuning_layers(model, unfreeze_from_block=17)
    assert summary["frozen_feature_blocks"] == list(range(17))
    assert summary["unfrozen_feature_blocks"] == [17, 18]

    for idx in range(17):
        assert all(not p.requires_grad for p in model.features[idx].parameters())
    for idx in (17, 18):
        assert all(p.requires_grad for p in model.features[idx].parameters())
    assert all(p.requires_grad for p in model.classifier.parameters())


def test_finetuned_checkpoint_loads_on_cpu_and_preserves_baseline() -> None:
    """Verify fine-tuned checkpoint loads separately without modifying baseline artifacts."""
    assert BEST_BASELINE_CKPT.is_file()
    assert BEST_FINETUNED_CKPT.is_file()
    assert FINETUNED_MAPPING.is_file()

    # Baseline metrics must remain completely untouched.
    baseline_eval = json.loads(
        (BASELINE_DIR / "evaluation_metrics.json").read_text(encoding="utf-8")
    )
    assert baseline_eval["accuracy"] == 0.6748
    assert baseline_eval["macro_f1"] == 0.6604

    ft_model, ft_c2i, ft_i2c, ft_ckpt = load_rice_disease_checkpoint(
        BEST_FINETUNED_CKPT, FINETUNED_MAPPING
    )
    assert next(ft_model.parameters()).device.type == "cpu"
    assert ft_ckpt["model_version"] == "1.1.0-finetuned"
    assert ft_ckpt["unfrozen_feature_blocks"] == [17, 18]
    assert len(ft_c2i) == EXPECTED_NUM_CLASSES
    assert len(ft_i2c) == EXPECTED_NUM_CLASSES

    base_ckpt = torch.load(BEST_BASELINE_CKPT, map_location="cpu", weights_only=True)
    assert ft_ckpt["model_version"] != base_ckpt["model_version"]


def test_finetuned_model_cpu_inference_on_test_image() -> None:
    """Verify CPU inference on the fine-tuned checkpoint returns valid 8-class probabilities."""
    ft_model, _, ft_i2c, _ = load_rice_disease_checkpoint(
        BEST_FINETUNED_CKPT, FINETUNED_MAPPING
    )
    test_img = next(Path("data/processed/rice_disease/test").rglob("*.jpg"))
    result = predict_rice_disease_from_image(ft_model, ft_i2c, test_img)

    assert result["logits_shape"] == [1, 8]
    assert result["predicted_class"] in set(ft_i2c.values())
    assert 0.0 <= result["confidence"] <= 1.0
    assert len(result["probabilities"]) == 8
    assert pytest.approx(sum(result["probabilities"].values()), abs=0.01) == 1.0

    with pytest.raises(InvalidImageError):
        predict_rice_disease_from_image(ft_model, ft_i2c, b"corrupt-bytes")


def test_comparison_artifact_matches_validation_selection_rule() -> None:
    """Verify comparison JSON records validation-based selection without test leakage."""
    assert COMPARISON_JSON.is_file()
    cmp_data = json.loads(COMPARISON_JSON.read_text(encoding="utf-8"))
    val = cmp_data["validation"]
    improved = val["finetuned_val_macro_f1"] > val["baseline_val_macro_f1"]
    assert cmp_data["improved_over_baseline_validation"] is improved
    expected_pref = "finetuned" if improved else "baseline"
    assert cmp_data["preferred_model"] == expected_pref
