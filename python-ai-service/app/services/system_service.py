"""Service layer for system status, health, and service metadata."""

from datetime import datetime, timezone

from app.core.config import Settings
from app.models.crop_recommendation_model import crop_model_loader
from app.models.rice_disease_model import rice_model_loader
from app.schemas.system import (
    AIModuleInfo,
    HealthResponse,
    RootResponse,
    ServiceInfoResponse,
)


def _build_supported_ai_modules(settings: Settings) -> list[AIModuleInfo]:
    """Build registered AI module descriptors reflecting live model readiness."""
    crop_status = (
        "loaded"
        if crop_model_loader.is_available(settings.crop_model_path)
        else "not_loaded"
    )
    rice_status = (
        "loaded"
        if rice_model_loader.is_available(settings.rice_model_path)
        else "not_loaded"
    )
    return [
        AIModuleInfo(
            id="crop-recommendation",
            name="Crop Recommendation",
            description="Recommends suitable crops based on soil nutrients and climatic parameters.",
            status=crop_status,
        ),
        AIModuleInfo(
            id="plant-disease-detection",
            name="Plant Disease Detection",
            description="Identifies rice leaf diseases from uploaded leaf imagery.",
            status=rice_status,
        ),
        AIModuleInfo(
            id="soil-analysis",
            name="Soil Health & Fertilizer Advisory",
            description="Analyzes soil metrics to support nutrient and fertilizer guidance.",
            status="not_loaded",
        ),
        AIModuleInfo(
            id="yield-prediction",
            name="Crop Yield Prediction",
            description="Estimates expected crop yield using agronomic and weather features.",
            status="not_loaded",
        ),
    ]


def get_root_status(settings: Settings) -> RootResponse:
    """Return top-level service identification and running status."""
    return RootResponse(
        service=settings.app_name,
        status="running",
        version=settings.app_version,
        docs_url=settings.docs_url,
        timestamp=datetime.now(timezone.utc),
    )


def get_health_status(settings: Settings) -> HealthResponse:
    """Return health check metadata indicating the service is UP."""
    return HealthResponse(
        status="UP",
        service=settings.app_name,
        version=settings.app_version,
        environment=settings.environment,
        timestamp=datetime.now(timezone.utc),
    )


def get_service_info(settings: Settings) -> ServiceInfoResponse:
    """Return service metadata and registered AI module definitions."""
    return ServiceInfoResponse(
        service=settings.app_name,
        version=settings.app_version,
        description=settings.app_description,
        environment=settings.environment,
        api_prefix=settings.api_v1_prefix,
        supported_ai_modules=_build_supported_ai_modules(settings),
    )
