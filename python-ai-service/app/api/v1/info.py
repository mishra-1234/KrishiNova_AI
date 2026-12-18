"""Version 1 service metadata endpoint."""

from fastapi import APIRouter, Depends

from app.core.config import Settings, get_settings
from app.schemas.system import ServiceInfoResponse
from app.services.system_service import get_service_info

router = APIRouter(tags=["Service Info"])


@router.get(
    "/info",
    response_model=ServiceInfoResponse,
    summary="Get service information",
    description="Returns service name, version, and supported AI modules.",
)
async def read_service_info(
    settings: Settings = Depends(get_settings),
) -> ServiceInfoResponse:
    """Return service metadata and supported AI modules."""
    return get_service_info(settings)
