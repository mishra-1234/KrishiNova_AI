"""Tests for AI crop recommendation model loading, inference, validation, and errors."""

from pathlib import Path
from typing import Iterator

from fastapi.testclient import TestClient
import pandas as pd
import pytest

from app.core.config import Settings, get_settings
from app.main import app
from app.models.crop_recommendation_model import crop_model_loader
from training.preprocessing import clean_crop_dataset, split_crop_dataset

PREDICT_URL = "/api/v1/crop-recommendation/predict"
MODEL_INFO_URL = "/api/v1/crop-recommendation/model-info"


@pytest.fixture(autouse=True)
def reset_overrides_and_model_cache() -> Iterator[None]:
    """Ensure dependency overrides and model cache are clean around each test."""
    app.dependency_overrides.clear()
    crop_model_loader.clear_cache()
    yield
    app.dependency_overrides.clear()
    crop_model_loader.clear_cache()


def test_real_model_prediction_valid_input() -> None:
    """Verify real Joblib model loading and inference on valid soil/climate inputs."""
    with TestClient(app) as client:
        payload = {
            "nitrogen": 90.0,
            "phosphorus": 42.0,
            "potassium": 43.0,
            "temperature": 20.87,
            "humidity": 82.0,
            "ph": 6.5,
            "rainfall": 202.93,
        }
        response = client.post(PREDICT_URL, json=payload)

    assert response.status_code == 200
    data = response.json()
    assert data["success"] is True
    assert isinstance(data["recommended_crop"], str)
    assert data["recommended_crop"] == "rice"
    assert 0.0 <= data["confidence"] <= 1.0
    assert data["model_version"] == "1.0.0"

    top_3 = data["top_3_recommendations"]
    assert len(top_3) == 3
    assert top_3[0]["crop"] == data["recommended_crop"]
    assert top_3[0]["confidence"] == data["confidence"]
    confidences = [item["confidence"] for item in top_3]
    assert confidences == sorted(confidences, reverse=True)


def test_real_model_produces_distinct_predictions() -> None:
    """Verify predictions come from real ML inference rather than hardcoded outputs."""
    with TestClient(app) as client:
        apple_like = {
            "nitrogen": 20.0,
            "phosphorus": 134.0,
            "potassium": 200.0,
            "temperature": 22.6,
            "humidity": 92.3,
            "ph": 5.9,
            "rainfall": 112.7,
        }
        chickpea_like = {
            "nitrogen": 40.0,
            "phosphorus": 72.0,
            "potassium": 77.0,
            "temperature": 18.9,
            "humidity": 16.9,
            "ph": 7.3,
            "rainfall": 80.1,
        }
        resp_1 = client.post(PREDICT_URL, json=apple_like)
        resp_2 = client.post(PREDICT_URL, json=chickpea_like)

    assert resp_1.status_code == 200
    assert resp_2.status_code == 200
    crop_1 = resp_1.json()["recommended_crop"]
    crop_2 = resp_2.json()["recommended_crop"]
    assert crop_1 == "apple"
    assert crop_2 == "chickpea"
    assert crop_1 != crop_2


@pytest.mark.parametrize(
    "invalid_payload",
    [
        # Negative nitrogen
        {
            "nitrogen": -5.0,
            "phosphorus": 42.0,
            "potassium": 43.0,
            "temperature": 20.87,
            "humidity": 82.0,
            "ph": 6.5,
            "rainfall": 202.93,
        },
        # Humidity > 100%
        {
            "nitrogen": 90.0,
            "phosphorus": 42.0,
            "potassium": 43.0,
            "temperature": 20.87,
            "humidity": 120.0,
            "ph": 6.5,
            "rainfall": 202.93,
        },
        # pH > 14
        {
            "nitrogen": 90.0,
            "phosphorus": 42.0,
            "potassium": 43.0,
            "temperature": 20.87,
            "humidity": 82.0,
            "ph": 15.5,
            "rainfall": 202.93,
        },
        # Missing required field (rainfall)
        {
            "nitrogen": 90.0,
            "phosphorus": 42.0,
            "potassium": 43.0,
            "temperature": 20.87,
            "humidity": 82.0,
            "ph": 6.5,
        },
        # Non-numeric string
        {
            "nitrogen": "high",
            "phosphorus": 42.0,
            "potassium": 43.0,
            "temperature": 20.87,
            "humidity": 82.0,
            "ph": 6.5,
            "rainfall": 202.93,
        },
        # Unexpected extra field
        {
            "nitrogen": 90.0,
            "phosphorus": 42.0,
            "potassium": 43.0,
            "temperature": 20.87,
            "humidity": 82.0,
            "ph": 6.5,
            "rainfall": 202.93,
            "unknown_field": 123,
        },
    ],
)
def test_predict_invalid_inputs_return_422(invalid_payload: dict) -> None:
    """Verify strict Pydantic validation returns 422 with structured error payload."""
    with TestClient(app) as client:
        response = client.post(PREDICT_URL, json=invalid_payload)

    assert response.status_code == 422
    body = response.json()
    assert body["success"] is False
    assert body["error"]["code"] == "VALIDATION_ERROR"
    assert isinstance(body["error"]["details"], list)


def test_predict_unavailable_model_returns_503(tmp_path: Path) -> None:
    """Verify meaningful 503 response when the trained model artifact is missing."""
    missing_model_path = tmp_path / "missing_model.joblib"
    app.dependency_overrides[get_settings] = lambda: Settings(
        crop_model_path=missing_model_path
    )

    with TestClient(app) as client:
        response = client.post(
            PREDICT_URL,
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

    assert response.status_code == 503
    body = response.json()
    assert body["success"] is False
    assert body["error"]["code"] == "MODEL_UNAVAILABLE"


def test_predict_corrupted_model_returns_503(tmp_path: Path) -> None:
    """Verify 503 response when the model file exists but cannot be loaded."""
    corrupted_path = tmp_path / "corrupted.joblib"
    corrupted_path.write_bytes(b"not-a-valid-joblib-artifact")
    app.dependency_overrides[get_settings] = lambda: Settings(
        crop_model_path=corrupted_path
    )

    with TestClient(app) as client:
        response = client.post(
            PREDICT_URL,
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

    assert response.status_code == 503
    assert response.json()["error"]["code"] == "MODEL_UNAVAILABLE"


def test_model_info_endpoint_loaded() -> None:
    """Verify model-info exposes status, dataset metadata, metrics, and crops."""
    with TestClient(app) as client:
        response = client.get(MODEL_INFO_URL)

    assert response.status_code == 200
    data = response.json()
    assert data["model_status"] == "loaded"
    assert data["model_type"] == "RandomForestClassifier"
    assert data["model_version"] == "1.0.0"
    assert data["feature_columns"] == [
        "N",
        "P",
        "K",
        "temperature",
        "humidity",
        "ph",
        "rainfall",
    ]
    assert len(data["supported_crops"]) == 22
    assert data["dataset_info"]["license"] == "Apache-2.0"
    assert data["dataset_info"]["total_rows"] == 2200
    assert data["evaluation_metrics"]["accuracy"] > 0.9
    assert len(data["evaluation_metrics"]["confusion_matrix"]) == 22


def test_model_info_endpoint_unavailable(tmp_path: Path) -> None:
    """Verify model-info reports unavailable cleanly if artifact is missing."""
    app.dependency_overrides[get_settings] = lambda: Settings(
        crop_model_path=tmp_path / "does_not_exist.joblib"
    )
    with TestClient(app) as client:
        response = client.get(MODEL_INFO_URL)

    assert response.status_code == 200
    data = response.json()
    assert data["model_status"] == "unavailable"
    assert data["supported_crops"] == []


def test_preprocessing_drops_invalid_rows_and_stratifies() -> None:
    """Verify preprocessing drops missing/out-of-range/duplicate rows before split."""
    raw = pd.DataFrame(
        [
            {"N": 90, "P": 42, "K": 43, "temperature": 21.0, "humidity": 82.0, "ph": 6.5, "rainfall": 200.0, "label": "rice"},
            {"N": 90, "P": 42, "K": 43, "temperature": 21.0, "humidity": 82.0, "ph": 6.5, "rainfall": 200.0, "label": "rice"},  # duplicate
            {"N": 85, "P": 40, "K": 41, "temperature": 22.0, "humidity": 80.0, "ph": 6.4, "rainfall": 210.0, "label": "rice"},
            {"N": 20, "P": 130, "K": 200, "temperature": 22.0, "humidity": 90.0, "ph": 6.0, "rainfall": 110.0, "label": "apple"},
            {"N": 22, "P": 135, "K": 195, "temperature": 23.0, "humidity": 91.0, "ph": 5.9, "rainfall": 115.0, "label": "apple"},
            {"N": None, "P": 40, "K": 40, "temperature": 20.0, "humidity": 70.0, "ph": 6.5, "rainfall": 100.0, "label": "rice"},  # missing
            {"N": 50, "P": 40, "K": 40, "temperature": 20.0, "humidity": 150.0, "ph": 6.5, "rainfall": 100.0, "label": "rice"},  # invalid humidity
            {"N": 50, "P": 40, "K": 40, "temperature": 20.0, "humidity": 70.0, "ph": 16.0, "rainfall": 100.0, "label": "apple"},  # invalid pH
        ]
    )
    cleaned, summary = clean_crop_dataset(raw)
    assert summary["initial_rows"] == 8
    assert summary["dropped_missing_or_non_finite"] == 1
    assert summary["dropped_invalid_range"] == 2
    assert summary["dropped_duplicates"] == 1
    assert summary["final_rows"] == 4

    split = split_crop_dataset(cleaned, summary, test_size=0.5, random_state=42)
    assert len(split.X_train) == 2
    assert len(split.X_test) == 2
    assert sorted(split.y_train.tolist()) == ["apple", "rice"]
    assert sorted(split.y_test.tolist()) == ["apple", "rice"]
