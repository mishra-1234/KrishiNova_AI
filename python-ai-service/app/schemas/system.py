"""Schemas for root, health, and service metadata endpoints."""

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, Field


class RootResponse(BaseModel):
    """Response model for the root status endpoint."""

    service: str = Field(..., description="Name of the microservice.")
    status: Literal["running"] = Field(
        default="running", description="Current execution status of the service."
    )
    version: str = Field(..., description="Current service version.")
    docs_url: str = Field(..., description="Relative URL for Swagger documentation.")
    timestamp: datetime = Field(..., description="UTC timestamp of the response.")


class HealthResponse(BaseModel):
    """Response model for the service health check endpoint."""

    status: Literal["UP"] = Field(
        default="UP", description="Overall service health indicator."
    )
    service: str = Field(..., description="Name of the microservice.")
    version: str = Field(..., description="Current service version.")
    environment: str = Field(..., description="Active runtime environment.")
    timestamp: datetime = Field(..., description="UTC timestamp of the health check.")


class AIModuleInfo(BaseModel):
    """Metadata describing an AI module supported by the service."""

    id: str = Field(..., description="Unique module identifier.")
    name: str = Field(..., description="Human-readable module name.")
    description: str = Field(..., description="Purpose of the AI module.")
    status: str = Field(
        ..., description="Current readiness state of the module."
    )


class ServiceInfoResponse(BaseModel):
    """Response model for the versioned service information endpoint."""

    service: str = Field(..., description="Name of the microservice.")
    version: str = Field(..., description="Current service version.")
    description: str = Field(..., description="Overview of the microservice.")
    environment: str = Field(..., description="Active runtime environment.")
    api_prefix: str = Field(..., description="Base path for v1 API endpoints.")
    supported_ai_modules: list[AIModuleInfo] = Field(
        ..., description="AI modules registered or planned for this service."
    )
