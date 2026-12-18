"""Shared response and error schemas."""

from datetime import datetime
from typing import Any

from pydantic import BaseModel, Field


class ErrorDetail(BaseModel):
    """Structured error payload returned by exception handlers."""

    code: str = Field(..., description="Machine-readable error identifier.")
    message: str = Field(..., description="Human-readable error summary.")
    details: Any | None = Field(
        default=None, description="Optional validation or contextual error details."
    )
    path: str = Field(..., description="Request path where the error occurred.")
    timestamp: datetime = Field(..., description="UTC timestamp of the error.")


class ErrorResponse(BaseModel):
    """Standard error envelope for failed API requests."""

    success: bool = Field(default=False, description="Always false for error responses.")
    error: ErrorDetail
