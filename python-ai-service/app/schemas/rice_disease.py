"""Pydantic schemas for Rice Leaf Disease Detection endpoints."""

from typing import Literal

from pydantic import BaseModel, Field


class RiceDiseaseCandidate(BaseModel):
    """Single rice disease candidate with model softmax score."""

    disease: str = Field(..., description="Predicted rice leaf class label.")
    confidence: float = Field(
        ...,
        ge=0.0,
        le=1.0,
        description=(
            "Model softmax score across the 8 trained classes "
            "(not a guaranteed probability of disease)."
        ),
    )


class RiceDiseasePredictionResponse(BaseModel):
    """Response payload for rice leaf disease image classification."""

    success: bool = Field(default=True, description="True when inference succeeded.")
    predicted_disease: str = Field(
        ..., description="Top-scoring class from the 8 trained categories."
    )
    confidence: float = Field(
        ...,
        ge=0.0,
        le=1.0,
        description=(
            "Top class softmax score (not a guaranteed probability of disease)."
        ),
    )
    top_3_predictions: list[RiceDiseaseCandidate] = Field(
        ..., description="Top 3 classes ordered by model softmax score."
    )
    model_version: str = Field(..., description="Loaded model checkpoint version.")
    warning: str = Field(
        ...,
        description="Advisory disclaimer and low-confidence notice when applicable.",
    )


class RiceDiseaseModelInfoResponse(BaseModel):
    """Metadata, evaluation summary, and limitations for the rice disease model."""

    model_status: Literal["loaded", "unavailable"] = Field(
        ..., description="Whether the trained model checkpoint is loaded on CPU."
    )
    model_name: str | None = None
    model_version: str | None = None
    supported_classes: list[str] = Field(default_factory=list)
    image_size: list[int] = Field(default_factory=list)
    framework: str = Field(default="PyTorch (torch + torchvision)")
    cpu_inference_mode: bool = Field(default=True)
    test_accuracy: float | None = None
    test_macro_f1: float | None = None
    limitations: list[str] = Field(default_factory=list)
    message: str | None = None
