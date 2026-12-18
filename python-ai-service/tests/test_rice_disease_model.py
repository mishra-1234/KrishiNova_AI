"""Tests for MobileNetV2 rice leaf disease model loading, checkpoints, inference, and errors."""

import json
from pathlib import Path

from PIL import Image, ImageOps
import pytest
import torch

from app.models.rice_disease_model import (
    EXPECTED_NUM_CLASSES,
    InvalidImageError,
    build_mobilenet_v2_classifier,
    load_rice_disease_checkpoint,
    predict_rice_disease_from_image,
    preprocess_rice_image_for_inference,
    validate_class_mapping,
)

ARTIFACTS_DIR = Path("artifacts/rice_disease")
BEST_MODEL_PATH = ARTIFACTS_DIR / "best_model.pt"
CLASS_MAPPING_PATH = ARTIFACTS_DIR / "class_mapping.json"
CHECKPOINTS_DIR = ARTIFACTS_DIR / "checkpoints"

EXPECTED_CLASS_NAMES = {
    "Bacterial Leaf Blight",
    "Brown Spot",
    "Healthy Rice Leaf",
    "Leaf Blast",
    "Leaf scald",
    "Narrow Brown Leaf Spot",
    "Rice Hispa",
    "Sheath Blight",
}


def test_mobilenet_v2_model_builds_with_eight_class_output_shape() -> None:
    """Verify MobileNetV2 architecture builds on CPU and outputs (batch, 8) logits."""
    model = build_mobilenet_v2_classifier(num_classes=8, pretrained=False)
    model.eval()
    dummy = torch.randn(2, 3, 160, 160)
    with torch.inference_mode():
        logits = model(dummy)
    assert logits.device.type == "cpu"
    assert tuple(logits.shape) == (2, EXPECTED_NUM_CLASSES)


def test_best_checkpoint_and_epoch_checkpoints_load_on_cpu() -> None:
    """Verify best_model.pt and per-epoch checkpoints exist and load on CPU."""
    assert BEST_MODEL_PATH.is_file(), "best_model.pt must exist after training"
    assert CLASS_MAPPING_PATH.is_file(), "class_mapping.json must exist after training"

    model, class_to_idx, idx_to_class, checkpoint = load_rice_disease_checkpoint(
        BEST_MODEL_PATH, CLASS_MAPPING_PATH
    )
    assert next(model.parameters()).device.type == "cpu"
    assert checkpoint["model_architecture"] == "mobilenet_v2"
    assert set(class_to_idx.keys()) == EXPECTED_CLASS_NAMES
    assert set(idx_to_class.values()) == EXPECTED_CLASS_NAMES

    epoch_ckpts = sorted(CHECKPOINTS_DIR.glob("epoch_*.pt"))
    assert len(epoch_ckpts) >= 1
    for ckpt_path in epoch_ckpts:
        ep_model, ep_c2i, _, _ = load_rice_disease_checkpoint(ckpt_path, CLASS_MAPPING_PATH)
        assert ep_c2i == class_to_idx
        assert next(ep_model.parameters()).device.type == "cpu"


def test_class_mapping_consistency_and_mismatch_detection(tmp_path: Path) -> None:
    """Verify mapping validation and mismatch rejection against checkpoint."""
    mapping = json.loads(CLASS_MAPPING_PATH.read_text(encoding="utf-8"))
    assert mapping["num_classes"] == EXPECTED_NUM_CLASSES
    assert set(mapping["classes"]) == EXPECTED_CLASS_NAMES
    idx_to_class = validate_class_mapping(mapping["class_to_idx"], EXPECTED_NUM_CLASSES)
    assert {str(k): v for k, v in idx_to_class.items()} == mapping["idx_to_class"]

    bad_mapping_path = tmp_path / "bad_mapping.json"
    bad_c2i = dict(mapping["class_to_idx"])
    # Swap two class indices to create inconsistency
    first_cls, second_cls = mapping["classes"][0], mapping["classes"][1]
    bad_c2i[first_cls], bad_c2i[second_cls] = bad_c2i[second_cls], bad_c2i[first_cls]
    bad_mapping_path.write_text(json.dumps({"class_to_idx": bad_c2i}), encoding="utf-8")

    with pytest.raises(ValueError, match="Mismatch"):
        load_rice_disease_checkpoint(BEST_MODEL_PATH, bad_mapping_path)


def test_cpu_inference_on_test_image_and_output_structure() -> None:
    """Verify CPU inference on a real preprocessed test image returns 8-class probabilities."""
    model, _, idx_to_class, _ = load_rice_disease_checkpoint(
        BEST_MODEL_PATH, CLASS_MAPPING_PATH
    )
    sample_test_img = next(Path("data/processed/rice_disease/test").rglob("*.jpg"))
    result = predict_rice_disease_from_image(model, idx_to_class, sample_test_img)

    assert result["logits_shape"] == [1, 8]
    assert result["predicted_class"] in EXPECTED_CLASS_NAMES
    assert 0.0 <= result["confidence"] <= 1.0
    assert len(result["probabilities"]) == 8
    assert pytest.approx(sum(result["probabilities"].values()), abs=0.01) == 1.0
    assert len(result["top_3_predictions"]) == 3


def test_preprocessing_corrects_exif_for_inference(tmp_path: Path) -> None:
    """Verify inference preprocessing handles EXIF orientation and returns (1, 3, 160, 160)."""
    img = Image.new("RGB", (120, 60), (20, 160, 30))
    exif = img.getexif()
    exif[274] = 6
    img_path = tmp_path / "exif_sample.jpg"
    img.save(img_path, format="JPEG", exif=exif)

    tensor = preprocess_rice_image_for_inference(img_path)
    assert tuple(tensor.shape) == (1, 3, 160, 160)
    assert tensor.dtype == torch.float32
    assert tensor.device.type == "cpu"


def test_invalid_image_handling(tmp_path: Path) -> None:
    """Verify empty bytes, corrupted payloads, non-image files, and missing paths raise InvalidImageError."""
    model, _, idx_to_class, _ = load_rice_disease_checkpoint(
        BEST_MODEL_PATH, CLASS_MAPPING_PATH
    )

    with pytest.raises(InvalidImageError, match="empty"):
        predict_rice_disease_from_image(model, idx_to_class, b"")

    with pytest.raises(InvalidImageError, match="corrupted"):
        predict_rice_disease_from_image(model, idx_to_class, b"not-an-image-bytes")

    txt_file = tmp_path / "fake.jpg"
    txt_file.write_text("this is plain text, not JPEG", encoding="utf-8")
    with pytest.raises(InvalidImageError, match="corrupted"):
        predict_rice_disease_from_image(model, idx_to_class, txt_file)

    with pytest.raises(InvalidImageError, match="not found"):
        predict_rice_disease_from_image(model, idx_to_class, tmp_path / "missing.jpg")
