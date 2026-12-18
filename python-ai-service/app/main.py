"""FastAPI application entrypoint for the KrishiNova AI microservice."""

from contextlib import asynccontextmanager
from typing import AsyncIterator

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api.system import router as system_router
from app.api.v1.router import api_v1_router
from app.core.config import get_settings
from app.core.exceptions import ModelUnavailableError, register_exception_handlers
from app.models.rice_disease_model import rice_model_loader
from app.schemas.common import ErrorResponse


@asynccontextmanager
async def _lifespan(_application: FastAPI) -> AsyncIterator[None]:
    """Preload available ML artifacts once at startup without failing boot if missing."""
    settings = get_settings()
    try:
        rice_model_loader.get_artifact(settings.rice_model_path)
    except ModelUnavailableError:
        pass
    yield


def create_application() -> FastAPI:
    """Build and configure the FastAPI application instance."""
    settings = get_settings()

    application = FastAPI(
        title=settings.app_name,
        description=settings.app_description,
        version=settings.app_version,
        docs_url=settings.docs_url,
        redoc_url=settings.redoc_url,
        openapi_url=settings.openapi_url,
        lifespan=_lifespan,
        responses={
            422: {"model": ErrorResponse, "description": "Validation Error"},
            500: {"model": ErrorResponse, "description": "Internal Server Error"},
        },
    )

    application.add_middleware(
        CORSMiddleware,
        allow_origins=settings.cors_origins,
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    register_exception_handlers(application)

    application.include_router(system_router)
    application.include_router(api_v1_router, prefix=settings.api_v1_prefix)

    return application


app = create_application()
