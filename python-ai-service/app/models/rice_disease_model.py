"""CPU-only MobileNetV2 model builder, checkpoint loader, and inference helper."""

from dataclasses import dataclass
import io
import json
from pathlib import Path
from threading import Lock, Semaphore
from typing import Any

import numpy as np
from PIL import Image, ImageOps, UnidentifiedImageError
import torch
import torch.nn as nn
from torchvision.models import MobileNet_V2_Weights, mobilenet_v2

from app.core.exceptions import InvalidUploadError, ModelUnavailableError

IMAGE_SIZE: tuple[int, int] = (160, 160)
PAD_COLOR: tuple[int, int, int] = (0, 0, 0)
IMAGENET_MEAN: tuple[float, float, float] = (0.485, 0.456, 0.406)
IMAGENET_STD: tuple[float, float, float] = (0.229, 0.224, 0.225)
EXPECTED_NUM_CLASSES = 8
ALLOWED_IMAGE_FORMATS: frozenset[str] = frozenset({"JPEG", "PNG", "WEBP"})
ALLOWED_EXTENSIONS: frozenset[str] = frozenset({".jpg", ".jpeg", ".png", ".webp"})
ALLOWED_MIME_TYPES: frozenset[str] = frozenset(
    {"image/jpeg", "image/jpg", "image/png", "image/webp", "application/octet-stream"}
)


class InvalidImageError(ValueError):
    """Raised when an input image is missing, unreadable, empty, or corrupted."""


def build_mobilenet_v2_classifier(
    num_classes: int = EXPECTED_NUM_CLASSES,
    pretrained: bool = True,
    dropout: float = 0.2,
) -> nn.Module:
    """Build a MobileNetV2 classifier with optional official ImageNet pretrained weights."""
    if num_classes < 2:
        raise ValueError(f"num_classes must be >= 2, got {num_classes}.")

    weights = MobileNet_V2_Weights.IMAGENET1K_V1 if pretrained else None
    try:
        model = mobilenet_v2(weights=weights)
    except Exception as exc:
        if pretrained:
            raise RuntimeError(
                "Failed to download or load official MobileNetV2 ImageNet weights. "
                "Do not fall back to random initialization."
            ) from exc
        raise

    in_features = model.classifier[-1].in_features
    model.classifier = nn.Sequential(
        nn.Dropout(p=dropout),
        nn.Linear(in_features, num_classes),
    )
    return model


def load_pil_image(source: Path | bytes | Image.Image) -> Image.Image:
    """Validate and decode an image from a path, raw bytes, or PIL Image."""
    if isinstance(source, Image.Image):
        img = source.copy()
        img.load()
        return img

    if isinstance(source, bytes):
        if not source:
            raise InvalidImageError("Image bytes payload is empty.")
        try:
            with Image.open(io.BytesIO(source)) as img:
                img.verify()
            with Image.open(io.BytesIO(source)) as img2:
                img2.load()
                return img2.copy()
        except (UnidentifiedImageError, OSError, ValueError) as exc:
            raise InvalidImageError(f"Invalid or corrupted image bytes: {exc}") from exc

    if isinstance(source, Path):
        if not source.is_file():
            raise InvalidImageError(f"Image file not found: {source}")
        try:
            with Image.open(source) as img:
                img.verify()
            with Image.open(source) as img2:
                img2.load()
                return img2.copy()
        except (UnidentifiedImageError, OSError, ValueError) as exc:
            raise InvalidImageError(
                f"Invalid or corrupted image file '{source}': {exc}"
            ) from exc

    raise InvalidImageError(f"Unsupported image source type: {type(source).__name__}")


def pil_to_normalized_tensor(image: Image.Image) -> torch.Tensor:
    """Convert an RGB PIL image (already EXIF-corrected/padded) to a CHW float32 tensor."""
    arr = np.asarray(image, dtype=np.float32) / 255.0
    if arr.ndim != 3 or arr.shape[2] != 3:
        raise InvalidImageError(f"Expected 3-channel RGB image, got shape {arr.shape}.")
    mean = np.asarray(IMAGENET_MEAN, dtype=np.float32)
    std = np.asarray(IMAGENET_STD, dtype=np.float32)
    normalized = (arr - mean) / std
    chw = np.transpose(normalized, (2, 0, 1))
    return torch.from_numpy(np.ascontiguousarray(chw))


def preprocess_rice_image_for_inference(
    source: Path | bytes | Image.Image,
    image_size: tuple[int, int] = IMAGE_SIZE,
) -> torch.Tensor:
    """Validate, EXIF-transpose, RGB-convert, aspect-pad, and normalize for MobileNetV2."""
    img = load_pil_image(source)
    transposed = ImageOps.exif_transpose(img)
    rgb = transposed.convert("RGB")
    padded = ImageOps.pad(
        rgb,
        image_size,
        method=Image.Resampling.LANCZOS,
        color=PAD_COLOR,
        centering=(0.5, 0.5),
    )
    tensor = pil_to_normalized_tensor(padded)
    return tensor.unsqueeze(0)  # (1, 3, H, W)


def validate_class_mapping(
    class_to_idx: dict[str, int],
    expected_num_classes: int = EXPECTED_NUM_CLASSES,
) -> dict[int, str]:
    """Validate bidirectional class-to-index mapping and return idx_to_class."""
    if not isinstance(class_to_idx, dict) or len(class_to_idx) != expected_num_classes:
        raise ValueError(
            f"Expected {expected_num_classes} classes in class mapping, "
            f"got {len(class_to_idx) if isinstance(class_to_idx, dict) else type(class_to_idx)}."
        )
    indices = sorted(class_to_idx.values())
    if indices != list(range(expected_num_classes)):
        raise ValueError(
            f"Class indices must form contiguous range 0..{expected_num_classes - 1}, got {indices}."
        )
    return {int(idx): str(label) for label, idx in class_to_idx.items()}


def load_rice_disease_checkpoint(
    checkpoint_path: Path,
    class_mapping_path: Path | None = None,
) -> tuple[nn.Module, dict[str, int], dict[int, str], dict[str, Any]]:
    """Load a saved MobileNetV2 checkpoint strictly on CPU and verify class consistency."""
    if not checkpoint_path.is_file():
        raise FileNotFoundError(f"Checkpoint file not found: {checkpoint_path}")

    checkpoint = torch.load(checkpoint_path, map_location="cpu", weights_only=True)
    if not isinstance(checkpoint, dict) or "model_state_dict" not in checkpoint:
        raise ValueError("Invalid checkpoint structure: missing 'model_state_dict'.")

    class_to_idx = checkpoint.get("class_to_idx")
    idx_to_class = validate_class_mapping(class_to_idx)

    if class_mapping_path is not None:
        if not class_mapping_path.is_file():
            raise FileNotFoundError(f"Class mapping file not found: {class_mapping_path}")
        mapping_json = json.loads(class_mapping_path.read_text(encoding="utf-8"))
        json_c2i = mapping_json.get("class_to_idx")
        if json_c2i != class_to_idx:
            raise ValueError(
                "Mismatch between checkpoint class_to_idx and class_mapping.json."
            )

    model = build_mobilenet_v2_classifier(
        num_classes=len(idx_to_class),
        pretrained=False,
    )
    model.load_state_dict(checkpoint["model_state_dict"], strict=True)
    model.to(torch.device("cpu"))
    model.eval()
    return model, dict(class_to_idx), idx_to_class, checkpoint


def predict_rice_disease_from_image(
    model: nn.Module,
    idx_to_class: dict[int, str],
    image_source: Path | bytes | Image.Image,
) -> dict[str, Any]:
    """Run single-image CPU inference and return class prediction and probabilities."""
    input_tensor = preprocess_rice_image_for_inference(image_source).to(
        torch.device("cpu")
    )
    model.eval()
    with torch.inference_mode():
        logits = model(input_tensor)
        if logits.ndim != 2 or logits.shape != (1, len(idx_to_class)):
            raise RuntimeError(
                f"Unexpected model output shape {tuple(logits.shape)}; "
                f"expected (1, {len(idx_to_class)})."
            )
        probs = torch.softmax(logits, dim=1)[0].cpu().numpy()

    ranked = sorted(
        [(idx_to_class[i], float(probs[i])) for i in range(len(idx_to_class))],
        key=lambda item: item[1],
        reverse=True,
    )
    return {
        "predicted_class": ranked[0][0],
        "confidence": round(ranked[0][1], 4),
        "logits_shape": list(logits.shape),
        "probabilities": {name: round(prob, 4) for name, prob in ranked},
        "top_3_predictions": [
            {"class": name, "confidence": round(prob, 4)} for name, prob in ranked[:3]
        ],
    }


def validate_and_preprocess_upload(
    raw_bytes: bytes,
    filename: str | None = None,
    content_type: str | None = None,
    image_size: tuple[int, int] = IMAGE_SIZE,
) -> torch.Tensor:
    """Strictly verify upload bytes, format (JPG/JPEG/PNG/WEBP), and preprocess on CPU."""
    if not raw_bytes:
        raise InvalidUploadError(
            message="Uploaded image file is empty.",
            code="EMPTY_IMAGE_UPLOAD",
            status_code=400,
        )

    if filename:
        ext = Path(filename).suffix.lower()
        if ext and ext not in ALLOWED_EXTENSIONS:
            raise InvalidUploadError(
                message="Unsupported file extension. Allowed formats: JPG, JPEG, PNG, WEBP.",
                code="UNSUPPORTED_IMAGE_FORMAT",
                status_code=415,
            )

    if content_type:
        normalized_mime = content_type.split(";")[0].strip().lower()
        if normalized_mime and normalized_mime not in ALLOWED_MIME_TYPES:
            raise InvalidUploadError(
                message="Unsupported media type. Allowed formats: JPG, JPEG, PNG, WEBP.",
                code="UNSUPPORTED_IMAGE_FORMAT",
                status_code=415,
            )

    try:
        with Image.open(io.BytesIO(raw_bytes)) as probe_img:
            detected_format = (probe_img.format or "").upper()
            if detected_format not in ALLOWED_IMAGE_FORMATS:
                raise InvalidUploadError(
                    message=(
                        "Unsupported image content format. "
                        "Only JPG, JPEG, PNG, and WEBP images are accepted."
                    ),
                    code="UNSUPPORTED_IMAGE_FORMAT",
                    status_code=415,
                )
            probe_img.verify()

        with Image.open(io.BytesIO(raw_bytes)) as img:
            if (img.format or "").upper() not in ALLOWED_IMAGE_FORMATS:
                raise InvalidUploadError(
                    message="Unsupported image content format.",
                    code="UNSUPPORTED_IMAGE_FORMAT",
                    status_code=415,
                )
            img.load()
            transposed = ImageOps.exif_transpose(img)
            rgb = transposed.convert("RGB")
            padded = ImageOps.pad(
                rgb,
                image_size,
                method=Image.Resampling.LANCZOS,
                color=PAD_COLOR,
                centering=(0.5, 0.5),
            )
            tensor = pil_to_normalized_tensor(padded)
            return tensor.unsqueeze(0)
    except InvalidUploadError:
        raise
    except (UnidentifiedImageError, Image.DecompressionBombError, OSError, ValueError) as exc:
        raise InvalidUploadError(
            message="Uploaded file is corrupted or not a valid image.",
            code="INVALID_IMAGE_FILE",
            status_code=400,
        ) from exc


@dataclass(frozen=True)
class RiceDiseaseArtifact:
    """Cached MobileNetV2 model and companion metadata loaded from disk."""

    model: nn.Module
    class_to_idx: dict[str, int]
    idx_to_class: dict[int, str]
    checkpoint_metadata: dict[str, Any]
    metadata: dict[str, Any]
    evaluation_metrics: dict[str, Any]
    model_path: Path


class RiceDiseaseModelLoader:
    """Thread-safe lazy loader and concurrency-bounded CPU inference gate."""

    def __init__(self, max_concurrent_inferences: int = 1) -> None:
        self._lock = Lock()
        # Serialize CPU PyTorch inference on an 8GB laptop to prevent concurrent RAM spikes.
        self._inference_semaphore = Semaphore(max_concurrent_inferences)
        self._cached_path: Path | None = None
        self._cached_mtime: float | None = None
        self._cached_artifact: RiceDiseaseArtifact | None = None

    def clear_cache(self) -> None:
        """Reset cached model state (useful for test isolation)."""
        with self._lock:
            self._cached_path = None
            self._cached_mtime = None
            self._cached_artifact = None

    def get_artifact(self, model_path: Path) -> RiceDiseaseArtifact:
        """Return cached CPU model artifact or raise ModelUnavailableError."""
        resolved_path = model_path.resolve()
        if not resolved_path.is_file():
            raise ModelUnavailableError(
                message="Rice leaf disease model checkpoint is unavailable.",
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

            artifact_dir = resolved_path.parent
            mapping_path = artifact_dir / "class_mapping.json"
            metadata_path = artifact_dir / "model_metadata.json"
            eval_path = artifact_dir / "evaluation_metrics.json"

            try:
                model, class_to_idx, idx_to_class, ckpt_meta = load_rice_disease_checkpoint(
                    resolved_path,
                    mapping_path if mapping_path.is_file() else None,
                )
            except Exception as exc:
                raise ModelUnavailableError(
                    message="Failed to load rice leaf disease model checkpoint.",
                    details={"error": str(exc)},
                ) from exc

            metadata: dict[str, Any] = {}
            if metadata_path.is_file():
                metadata = json.loads(metadata_path.read_text(encoding="utf-8"))

            evaluation_metrics: dict[str, Any] = {}
            if eval_path.is_file():
                evaluation_metrics = json.loads(eval_path.read_text(encoding="utf-8"))

            artifact = RiceDiseaseArtifact(
                model=model,
                class_to_idx=class_to_idx,
                idx_to_class=idx_to_class,
                checkpoint_metadata=ckpt_meta,
                metadata=metadata,
                evaluation_metrics=evaluation_metrics,
                model_path=resolved_path,
            )
            self._cached_path = resolved_path
            self._cached_mtime = current_mtime
            self._cached_artifact = artifact
            return artifact

    def is_available(self, model_path: Path) -> bool:
        """Return True if the checkpoint exists and loads cleanly."""
        try:
            self.get_artifact(model_path)
            return True
        except ModelUnavailableError:
            return False

    def predict_tensor(
        self,
        artifact: RiceDiseaseArtifact,
        input_tensor: torch.Tensor,
    ) -> list[tuple[str, float]]:
        """Run CPU-only softmax inference under bounded concurrency."""
        with self._inference_semaphore:
            artifact.model.eval()
            with torch.inference_mode():
                logits = artifact.model(input_tensor.to(torch.device("cpu")))
                probs = torch.softmax(logits, dim=1)[0].cpu().numpy()

        return sorted(
            [
                (artifact.idx_to_class[i], float(probs[i]))
                for i in range(len(artifact.idx_to_class))
            ],
            key=lambda item: item[1],
            reverse=True,
        )


rice_model_loader = RiceDiseaseModelLoader(max_concurrent_inferences=1)
