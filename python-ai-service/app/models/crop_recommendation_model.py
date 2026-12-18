"""Loader and in-memory cache for the crop recommendation Joblib artifact."""

from dataclasses import dataclass
from pathlib import Path
from threading import Lock
from typing import Any

import joblib

from app.core.exceptions import ModelUnavailableError


@dataclass(frozen=True)
class CropRecommendationArtifact:
    """Validated ML model bundle loaded from disk."""

    model: Any
    feature_columns: list[str]
    supported_crops: list[str]
    metadata: dict[str, Any]
    model_path: Path


class CropRecommendationModelLoader:
    """Thread-safe lazy loader for the crop recommendation model artifact."""

    def __init__(self) -> None:
        self._lock = Lock()
        self._cached_path: Path | None = None
        self._cached_mtime: float | None = None
        self._cached_artifact: CropRecommendationArtifact | None = None

    def clear_cache(self) -> None:
        """Reset any cached model artifact (useful in tests or reloads)."""
        with self._lock:
            self._cached_path = None
            self._cached_mtime = None
            self._cached_artifact = None

    def get_artifact(self, model_path: Path) -> CropRecommendationArtifact:
        """Return the loaded model artifact or raise ModelUnavailableError."""
        resolved_path = model_path.resolve()
        if not resolved_path.is_file():
            raise ModelUnavailableError(
                message=(
                    "Crop recommendation model artifact was not found. "
                    "Train the model before calling prediction endpoints."
                ),
                details={"expected_path": str(resolved_path)},
            )

        current_mtime = resolved_path.stat().st_mtime
        with self._lock:
            if (
                self._cached_artifact is not None
                and self._cached_path == resolved_path
                and self._cached_mtime == current_mtime
            ):
                return self._cached_artifact

            try:
                bundle = joblib.load(resolved_path)
            except Exception as exc:
                raise ModelUnavailableError(
                    message="Failed to load crop recommendation model artifact.",
                    details={"error": str(exc)},
                ) from exc

            artifact = self._validate_bundle(bundle, resolved_path)
            self._cached_path = resolved_path
            self._cached_mtime = current_mtime
            self._cached_artifact = artifact
            return artifact

    def is_available(self, model_path: Path) -> bool:
        """Return True if the model artifact exists and passes validation."""
        try:
            self.get_artifact(model_path)
            return True
        except ModelUnavailableError:
            return False

    @staticmethod
    def _validate_bundle(
        bundle: Any, resolved_path: Path
    ) -> CropRecommendationArtifact:
        if not isinstance(bundle, dict):
            raise ModelUnavailableError(
                message="Invalid crop recommendation model artifact format."
            )

        model = bundle.get("model")
        feature_columns = bundle.get("feature_columns")
        supported_crops = bundle.get("supported_crops")
        metadata = bundle.get("metadata")

        if (
            model is None
            or not hasattr(model, "predict_proba")
            or not hasattr(model, "classes_")
            or not isinstance(feature_columns, list)
            or not feature_columns
            or not isinstance(supported_crops, list)
            or not supported_crops
            or not isinstance(metadata, dict)
        ):
            raise ModelUnavailableError(
                message="Crop recommendation model artifact is incomplete or corrupted.",
                details={"path": str(resolved_path)},
            )

        return CropRecommendationArtifact(
            model=model,
            feature_columns=list(feature_columns),
            supported_crops=list(supported_crops),
            metadata=metadata,
            model_path=resolved_path,
        )


crop_model_loader = CropRecommendationModelLoader()
