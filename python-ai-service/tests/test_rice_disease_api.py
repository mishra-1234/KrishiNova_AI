"""FastAPI endpoint tests for Rice Leaf Disease Detection."""

import io
from pathlib import Path
from typing import Iterator

from fastapi.testclient import TestClient
from PIL import Image
import pytest

from app.core.config import Settings, get_settings
from app.main import app
from app.models.rice_disease_model import rice_model_loader

PREDICT_URL = "/api/v1/rice-disease/predict"
MODEL_INFO_URL = "/api/v1/rice-disease/model-info"
CROP_PREDICT_URL = "/api/v1/crop-recommendation/predict"

EXPECTED_CLASSES = {
    "Bacterial Leaf Blight",
    "Brown Spot",
    "Healthy Rice Leaf",
    "Leaf Blast",
    "Leaf scald",
    "Narrow Brown Leaf Spot",
    "Rice Hispa",
    "Sheath Blight",
}


@pytest.fixture(autouse=True)
def reset_overrides_and_rice_cache() -> Iterator[None]:
    """Keep FastAPI overrides and RiceDiseaseModelLoader cache isolated per test."""
    app.dependency_overrides.clear()
    rice_model_loader.clear_cache()
    yield
    app.dependency_overrides.clear()
    rice_model_loader.clear_cache()


def _encode_pil_image(img: Image.Image, fmt: str, **save_kwargs) -> bytes:
    buf = io.BytesIO()
    img.save(buf, format=fmt, **save_kwargs)
    return buf.getvalue()


def test_predict_valid_rice_leaf_jpeg_and_top3_structure() -> None:
    """Verify valid rice leaf image returns real CPU inference and top-3 structure."""
    sample_path = next(Path("data/processed/rice_disease/test").rglob("*.jpg"))
    image_bytes = sample_path.read_bytes()

    with TestClient(app) as client:
        response = client.post(
            PREDICT_URL,
            files={"file": ("rice_leaf.jpg", image_bytes, "image/jpeg")},
        )

    assert response.status_code == 200
    data = response.json()
    assert data["success"] is True
    assert data["predicted_disease"] in EXPECTED_CLASSES
    assert 0.0 <= data["confidence"] <= 1.0
    assert data["model_version"] == "1.1.0-finetuned"
    assert isinstance(data["warning"], str) and len(data["warning"]) > 10
    assert "pesticide" not in data["warning"].lower()

    top_3 = data["top_3_predictions"]
    assert len(top_3) == 3
    assert top_3[0]["disease"] == data["predicted_disease"]
    assert top_3[0]["confidence"] == data["confidence"]
    confidences = [item["confidence"] for item in top_3]
    assert confidences == sorted(confidences, reverse=True)
    for item in top_3:
        assert item["disease"] in EXPECTED_CLASSES
        assert 0.0 <= item["confidence"] <= 1.0


@pytest.mark.parametrize(
    ("img_format", "filename", "mime"),
    [
        ("PNG", "leaf.png", "image/png"),
        ("WEBP", "leaf.webp", "image/webp"),
    ],
)
def test_predict_supports_png_webp_and_exif_cpu_inference(
    img_format: str, filename: str, mime: str
) -> None:
    """Verify PNG, WEBP, and EXIF-rotated RGB inputs work cleanly on CPU."""
    sample_path = next(Path("data/processed/rice_disease/test").rglob("*.jpg"))
    with Image.open(sample_path) as img:
        exif = img.getexif()
        exif[274] = 6
        raw_bytes = _encode_pil_image(img, img_format, exif=exif) if img_format == "WEBP" else _encode_pil_image(img, img_format)

    with TestClient(app) as client:
        response = client.post(
            PREDICT_URL,
            files={"file": (filename, raw_bytes, mime)},
        )

    assert response.status_code == 200
    body = response.json()
    assert body["success"] is True
    assert body["predicted_disease"] in EXPECTED_CLASSES


def test_predict_low_confidence_warning_triggered() -> None:
    """Verify low-confidence threshold emits the explicit low-confidence warning."""
    app.dependency_overrides[get_settings] = lambda: Settings(
        rice_low_confidence_threshold=0.9999
    )
    sample_path = next(Path("data/processed/rice_disease/test").rglob("*.jpg"))
    with TestClient(app) as client:
        response = client.post(
            PREDICT_URL,
            files={"file": ("leaf.jpg", sample_path.read_bytes(), "image/jpeg")},
        )

    assert response.status_code == 200
    data = response.json()
    assert "low model confidence" in data["warning"].lower()
    assert "not a guaranteed probability of disease" in data["warning"].lower()


def test_model_info_endpoint() -> None:
    """Verify GET /api/v1/rice-disease/model-info returns fine-tuned model details."""
    with TestClient(app) as client:
        response = client.get(MODEL_INFO_URL)

    assert response.status_code == 200
    data = response.json()
    assert data["model_status"] == "loaded"
    assert "MobileNetV2" in data["model_name"]
    assert data["model_version"] == "1.1.0-finetuned"
    assert set(data["supported_classes"]) == EXPECTED_CLASSES
    assert data["image_size"] == [160, 160]
    assert "PyTorch" in data["framework"]
    assert data["cpu_inference_mode"] is True
    assert data["test_accuracy"] == 0.6789
    assert data["test_macro_f1"] == 0.6726
    assert isinstance(data["limitations"], list) and len(data["limitations"]) >= 4


def test_predict_empty_upload_returns_400() -> None:
    """Verify empty file upload is rejected with 400."""
    with TestClient(app) as client:
        response = client.post(
            PREDICT_URL,
            files={"file": ("empty.jpg", b"", "image/jpeg")},
        )

    assert response.status_code == 400
    body = response.json()
    assert body["success"] is False
    assert body["error"]["code"] == "EMPTY_IMAGE_UPLOAD"


def test_predict_corrupt_image_returns_400() -> None:
    """Verify corrupt bytes claiming to be JPEG are rejected with 400."""
    with TestClient(app) as client:
        response = client.post(
            PREDICT_URL,
            files={"file": ("corrupt.jpg", b"\xff\xd8\xff\xe0not-valid-jpeg-data", "image/jpeg")},
        )

    assert response.status_code == 400
    body = response.json()
    assert body["success"] is False
    assert body["error"]["code"] == "INVALID_IMAGE_FILE"


def test_predict_disguised_unsupported_format_returns_415() -> None:
    """Verify actual image content is checked (GIF disguised as .jpg is rejected)."""
    gif_img = Image.new("RGB", (64, 64), (10, 140, 20))
    gif_bytes = _encode_pil_image(gif_img, "GIF")

    with TestClient(app) as client:
        disguised_resp = client.post(
            PREDICT_URL,
            files={"file": ("disguised.jpg", gif_bytes, "image/jpeg")},
        )
        txt_resp = client.post(
            PREDICT_URL,
            files={"file": ("notes.txt", b"plain text", "text/plain")},
        )

    assert disguised_resp.status_code == 415
    assert disguised_resp.json()["error"]["code"] == "UNSUPPORTED_IMAGE_FORMAT"
    assert txt_resp.status_code == 415
    assert txt_resp.json()["error"]["code"] == "UNSUPPORTED_IMAGE_FORMAT"


def test_predict_file_exceeding_5mb_returns_413() -> None:
    """Verify uploads larger than 5 MB are rejected with 413."""
    oversized_bytes = b"\xff\xd8\xff" + (b"0" * (5 * 1024 * 1024 + 1024))
    with TestClient(app) as client:
        response = client.post(
            PREDICT_URL,
            files={"file": ("large.jpg", oversized_bytes, "image/jpeg")},
        )

    assert response.status_code == 413
    body = response.json()
    assert body["success"] is False
    assert body["error"]["code"] == "FILE_TOO_LARGE"


def test_predict_missing_checkpoint_returns_503(tmp_path: Path) -> None:
    """Verify missing checkpoint returns 503 on /predict and unavailable on /model-info."""
    missing_ckpt = tmp_path / "missing_best_finetuned_model.pt"
    app.dependency_overrides[get_settings] = lambda: Settings(rice_model_path=missing_ckpt)

    sample_img = Image.new("RGB", (64, 64), (30, 150, 40))
    sample_bytes = _encode_pil_image(sample_img, "JPEG")

    with TestClient(app) as client:
        pred_resp = client.post(
            PREDICT_URL,
            files={"file": ("leaf.jpg", sample_bytes, "image/jpeg")},
        )
        info_resp = client.get(MODEL_INFO_URL)

    assert pred_resp.status_code == 503
    assert pred_resp.json()["success"] is False
    assert pred_resp.json()["error"]["code"] == "MODEL_UNAVAILABLE"

    assert info_resp.status_code == 200
    assert info_resp.json()["model_status"] == "unavailable"


def test_existing_crop_recommendation_api_regression() -> None:
    """Verify existing Crop Recommendation endpoint continues to operate unchanged."""
    with TestClient(app) as client:
        response = client.post(
            CROP_PREDICT_URL,
            json={
                "nitrogen": 90.0,
                "phosphorus": 42.0,
                "potassium": 43.0,
                "temperature": 20.87,
                "humidity": 82.0,
                "ph": 6.5,
                "rainfall": 202.93,
            },
        )
    assert response.status_code == 200
    body = response.json()
    assert body["success"] is True
    assert body["recommended_crop"] == "rice"
