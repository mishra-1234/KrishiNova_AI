"""Root and health check endpoints."""

from fastapi import APIRouter, Depends

from app.core.config import Settings, get_settings
from app.schemas.system import HealthResponse, RootResponse
from app.services.system_service import get_health_status, get_root_status

router = APIRouter(tags=["System"])


@router.get(
    "/",
    response_model=RootResponse,
    summary="Service root status",
    description="Returns the KrishiNova AI microservice name and current running status.",
)
async def read_root(settings: Settings = Depends(get_settings)) -> RootResponse:
    """Return service name and running status."""
    return get_root_status(settings)


@router.get(
    "/health",
    response_model=HealthResponse,
    summary="Service health check",
    description="Returns UP when the FastAPI microservice is responsive.",
)
async def health_check(settings: Settings = Depends(get_settings)) -> HealthResponse:
    """Return service health status."""
    return get_health_status(settings)
