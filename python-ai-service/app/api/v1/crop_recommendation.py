"""Version 1 API endpoints for AI crop recommendation."""

from fastapi import APIRouter, Depends

from app.core.config import Settings, get_settings
from app.schemas.common import ErrorResponse
from app.schemas.crop_recommendation import (
    CropModelInfoResponse,
    CropRecommendationRequest,
    CropRecommendationResponse,
)
from app.services.crop_recommendation_service import (
    get_crop_model_info,
    predict_crop,
)

router = APIRouter(
    prefix="/crop-recommendation",
    tags=["Crop Recommendation"],
)


@router.post(
    "/predict",
    response_model=CropRecommendationResponse,
    summary="Predict recommended crop",
    description=(
        "Recommends the most suitable crop and top 3 candidates based on soil "
        "NPK ratios, pH, temperature, humidity, and rainfall."
    ),
    responses={
        503: {
            "model": ErrorResponse,
            "description": "Trained model artifact is unavailable.",
        }
    },
)
async def predict_crop_recommendation(
    payload: CropRecommendationRequest,
    settings: Settings = Depends(get_settings),
) -> CropRecommendationResponse:
    """Run ML inference for crop recommendation."""
    return predict_crop(payload, settings)


@router.get(
    "/model-info",
    response_model=CropModelInfoResponse,
    summary="Get crop recommendation model information",
    description=(
        "Returns model readiness status, dataset provenance, held-out test "
        "evaluation metrics, and supported crops."
    ),
)
async def read_crop_model_info(
    settings: Settings = Depends(get_settings),
) -> CropModelInfoResponse:
    """Return crop recommendation model metadata and evaluation metrics."""
    return get_crop_model_info(settings)
