"""Request-independent inference and metadata service for Rice Leaf Disease Detection."""

from app.core.config import Settings
from app.core.exceptions import (
    InvalidUploadError,
    ModelUnavailableError,
    PredictionError,
)
from app.models.rice_disease_model import (
    IMAGE_SIZE,
    RiceDiseaseModelLoader,
    rice_model_loader,
    validate_and_preprocess_upload,
)
from app.schemas.rice_disease import (
    RiceDiseaseCandidate,
    RiceDiseaseModelInfoResponse,
    RiceDiseasePredictionResponse,
)

LOW_CONFIDENCE_WARNING = (
    "Low model confidence score (softmax below threshold). This score reflects "
    "relative similarity among the 8 trained classes and is not a guaranteed "
    "probability of disease. Please capture a clearer, well-lit image of a single "
    "rice leaf or consult an agricultural specialist."
)
STANDARD_ADVISORY_WARNING = (
    "Softmax confidence reflects relative similarity across the 8 trained "
    "RiceyLeafDisease classes, not a guaranteed disease probability or field-level "
    "diagnostic accuracy. Verify visually or consult an agricultural specialist."
)


def _build_advisory_warning(confidence: float, threshold: float) -> str:
    """Return a clear, honest advisory disclaimer or low-confidence warning."""
    if confidence < threshold:
        return LOW_CONFIDENCE_WARNING
    return STANDARD_ADVISORY_WARNING


def predict_rice_disease_bytes(
    raw_bytes: bytes,
    settings: Settings,
    filename: str | None = None,
    content_type: str | None = None,
    loader: RiceDiseaseModelLoader = rice_model_loader,
) -> RiceDiseasePredictionResponse:
    """Validate uploaded image bytes, preprocess on CPU, and run MobileNetV2 inference."""
    if not raw_bytes:
        raise InvalidUploadError(
            message="Uploaded image file is empty.",
            code="EMPTY_IMAGE_UPLOAD",
            status_code=400,
        )

    if len(raw_bytes) > settings.rice_max_upload_bytes:
        raise InvalidUploadError(
            message=(
                f"Uploaded file exceeds maximum allowed size of "
                f"{settings.rice_max_upload_bytes // (1024 * 1024)} MB."
            ),
            code="FILE_TOO_LARGE",
            status_code=413,
        )

    artifact = loader.get_artifact(settings.rice_model_path)

    configured_size = tuple(
        artifact.metadata.get("hyperparameters", {}).get("image_size", list(IMAGE_SIZE))
    )
    input_tensor = validate_and_preprocess_upload(
        raw_bytes=raw_bytes,
        filename=filename,
        content_type=content_type,
        image_size=configured_size,
    )

    try:
        ranked = loader.predict_tensor(artifact, input_tensor)
    except Exception as exc:
        raise PredictionError(
            message="Failed to compute rice leaf disease prediction.",
            details={"error": str(exc)},
        ) from exc

    if not ranked:
        raise PredictionError("Model returned an empty class probability distribution.")

    top_3 = [
        RiceDiseaseCandidate(
            disease=disease_name,
            confidence=round(float(score), 4),
        )
        for disease_name, score in ranked[:3]
    ]
    top_prediction = top_3[0]
    model_version = str(
        artifact.metadata.get(
            "model_version",
            artifact.checkpoint_metadata.get("model_version", "unknown"),
        )
    )
    warning = _build_advisory_warning(
        top_prediction.confidence, settings.rice_low_confidence_threshold
    )

    return RiceDiseasePredictionResponse(
        success=True,
        predicted_disease=top_prediction.disease,
        confidence=top_prediction.confidence,
        top_3_predictions=top_3,
        model_version=model_version,
        warning=warning,
    )


def get_rice_model_info(
    settings: Settings,
    loader: RiceDiseaseModelLoader = rice_model_loader,
) -> RiceDiseaseModelInfoResponse:
    """Return rice disease model metadata, held-out test metrics, and limitations."""
    try:
        artifact = loader.get_artifact(settings.rice_model_path)
    except ModelUnavailableError as exc:
        return RiceDiseaseModelInfoResponse(
            model_status="unavailable",
            framework="PyTorch (torch + torchvision)",
            cpu_inference_mode=True,
            message=exc.message,
        )

    meta = artifact.metadata
    eval_metrics = artifact.evaluation_metrics
    hyperparams = meta.get("hyperparameters") or {}
    image_size = list(
        hyperparams.get(
            "image_size",
            artifact.checkpoint_metadata.get("image_size", list(IMAGE_SIZE)),
        )
    )
    limitations = list(meta.get("limitations") or [])
    field_note = (
        "Evaluated on the held-out RiceyLeafDisease test split only; field-level "
        "diagnostic accuracy across arbitrary farms, cameras, or non-rice leaves is not established."
    )
    if field_note not in limitations:
        limitations.append(field_note)

    return RiceDiseaseModelInfoResponse(
        model_status="loaded",
        model_name=meta.get(
            "model_name", "KrishiNova Rice Leaf Disease MobileNetV2"
        ),
        model_version=str(
            meta.get(
                "model_version",
                artifact.checkpoint_metadata.get("model_version", "unknown"),
            )
        ),
        supported_classes=sorted(artifact.class_to_idx.keys()),
        image_size=image_size,
        framework="PyTorch (torch + torchvision)",
        cpu_inference_mode=True,
        test_accuracy=eval_metrics.get("accuracy"),
        test_macro_f1=eval_metrics.get("macro_f1"),
        limitations=limitations,
    )
