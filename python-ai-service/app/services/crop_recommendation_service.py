"""Inference and metadata service for AI crop recommendation."""

import pandas as pd

from app.core.config import Settings
from app.core.exceptions import ModelUnavailableError, PredictionError
from app.models.crop_recommendation_model import (
    CropRecommendationModelLoader,
    crop_model_loader,
)
from app.schemas.crop_recommendation import (
    CropModelInfoResponse,
    CropRecommendationCandidate,
    CropRecommendationRequest,
    CropRecommendationResponse,
)


def _request_to_feature_map(request: CropRecommendationRequest) -> dict[str, float]:
    """Map validated API input fields to training feature column names."""
    return {
        "N": float(request.nitrogen),
        "P": float(request.phosphorus),
        "K": float(request.potassium),
        "temperature": float(request.temperature),
        "humidity": float(request.humidity),
        "ph": float(request.ph),
        "rainfall": float(request.rainfall),
    }


def predict_crop(
    request: CropRecommendationRequest,
    settings: Settings,
    loader: CropRecommendationModelLoader = crop_model_loader,
) -> CropRecommendationResponse:
    """Run real RandomForest probability inference for soil and climate inputs."""
    artifact = loader.get_artifact(settings.crop_model_path)
    feature_map = _request_to_feature_map(request)

    missing_features = [
        col for col in artifact.feature_columns if col not in feature_map
    ]
    if missing_features:
        raise PredictionError(
            message="Model feature schema does not match API input mapping.",
            details={"missing_features": missing_features},
        )

    ordered_row = {col: feature_map[col] for col in artifact.feature_columns}
    features_df = pd.DataFrame([ordered_row], columns=artifact.feature_columns)

    try:
        probabilities = artifact.model.predict_proba(features_df)[0]
        classes = [str(label) for label in artifact.model.classes_]
    except Exception as exc:
        raise PredictionError(
            message="Failed to compute crop recommendation prediction.",
            details={"error": str(exc)},
        ) from exc

    ranked = sorted(
        zip(classes, probabilities),
        key=lambda item: float(item[1]),
        reverse=True,
    )
    if not ranked:
        raise PredictionError("Model returned an empty class probability distribution.")

    top_3 = [
        CropRecommendationCandidate(
            crop=crop_name,
            confidence=round(float(prob), 4),
        )
        for crop_name, prob in ranked[:3]
    ]
    best = top_3[0]
    model_version = str(artifact.metadata.get("model_version", "unknown"))

    return CropRecommendationResponse(
        success=True,
        recommended_crop=best.crop,
        confidence=best.confidence,
        top_3_recommendations=top_3,
        model_version=model_version,
    )


def get_crop_model_info(
    settings: Settings,
    loader: CropRecommendationModelLoader = crop_model_loader,
) -> CropModelInfoResponse:
    """Return loaded model metadata, evaluation metrics, or unavailable status."""
    try:
        artifact = loader.get_artifact(settings.crop_model_path)
    except ModelUnavailableError as exc:
        return CropModelInfoResponse(
            model_status="unavailable",
            message=exc.message,
        )

    metadata = artifact.metadata
    return CropModelInfoResponse(
        model_status="loaded",
        model_name=metadata.get("model_name"),
        model_type=metadata.get("model_type"),
        model_version=metadata.get("model_version"),
        trained_at=metadata.get("trained_at"),
        feature_columns=artifact.feature_columns,
        supported_crops=artifact.supported_crops,
        dataset_info=metadata.get("dataset_info"),
        evaluation_metrics=metadata.get("evaluation_metrics"),
    )
