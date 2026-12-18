"""Version 1 API endpoints for Rice Leaf Disease Detection."""

from fastapi import APIRouter, Depends, File, UploadFile

from app.core.config import Settings, get_settings
from app.core.exceptions import InvalidUploadError
from app.schemas.common import ErrorResponse
from app.schemas.rice_disease import (
    RiceDiseaseModelInfoResponse,
    RiceDiseasePredictionResponse,
)
from app.services.rice_disease_service import (
    get_rice_model_info,
    predict_rice_disease_bytes,
)

router = APIRouter(
    prefix="/rice-disease",
    tags=["Rice Leaf Disease Detection"],
)

_READ_CHUNK_BYTES = 256 * 1024  # 256 KiB chunks to abort oversized uploads early


async def _read_bounded_upload(upload: UploadFile, max_bytes: int) -> bytes:
    """Read an uploaded file in bounded chunks without persisting to disk."""
    chunks: list[bytes] = []
    total_read = 0
    while True:
        chunk = await upload.read(_READ_CHUNK_BYTES)
        if not chunk:
            break
        total_read += len(chunk)
        if total_read > max_bytes:
            raise InvalidUploadError(
                message=(
                    f"Uploaded file exceeds maximum allowed size of "
                    f"{max_bytes // (1024 * 1024)} MB."
                ),
                code="FILE_TOO_LARGE",
                status_code=413,
            )
        chunks.append(chunk)
    return b"".join(chunks)


@router.post(
    "/predict",
    response_model=RiceDiseasePredictionResponse,
    summary="Predict rice leaf disease from an uploaded image",
    description=(
        "Classifies an uploaded rice leaf photo (JPG, JPEG, PNG, or WEBP; max 5 MB) "
        "across 8 trained classes using the CPU-only MobileNetV2 model."
    ),
    responses={
        400: {"model": ErrorResponse, "description": "Empty or corrupted image."},
        413: {"model": ErrorResponse, "description": "File exceeds 5 MB limit."},
        415: {"model": ErrorResponse, "description": "Unsupported image format."},
        503: {
            "model": ErrorResponse,
            "description": "Trained model checkpoint is unavailable.",
        },
    },
)
async def predict_rice_disease(
    file: UploadFile = File(
        ..., description="Rice leaf image (JPG, JPEG, PNG, or WEBP; maximum 5 MB)."
    ),
    settings: Settings = Depends(get_settings),
) -> RiceDiseasePredictionResponse:
    """Validate uploaded image in memory and run CPU-only MobileNetV2 inference."""
    try:
        raw_bytes = await _read_bounded_upload(file, settings.rice_max_upload_bytes)
        filename = file.filename
        content_type = file.content_type
    finally:
        await file.close()

    return predict_rice_disease_bytes(
        raw_bytes=raw_bytes,
        settings=settings,
        filename=filename,
        content_type=content_type,
    )


@router.get(
    "/model-info",
    response_model=RiceDiseaseModelInfoResponse,
    summary="Get rice leaf disease model information",
    description=(
        "Returns model metadata, supported classes, CPU inference mode, "
        "held-out test accuracy/macro-F1, and documented limitations."
    ),
)
async def read_rice_model_info(
    settings: Settings = Depends(get_settings),
) -> RiceDiseaseModelInfoResponse:
    """Return rice leaf disease model metadata and limitations."""
    return get_rice_model_info(settings)
