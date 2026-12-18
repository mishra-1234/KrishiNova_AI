"""Pydantic request and response schemas for AI crop recommendation."""

from typing import Literal

from pydantic import BaseModel, ConfigDict, Field


class CropRecommendationRequest(BaseModel):
    """Validated soil and climate inputs for crop recommendation."""

    model_config = ConfigDict(
        extra="forbid",
        json_schema_extra={
            "example": {
                "nitrogen": 90.0,
                "phosphorus": 42.0,
                "potassium": 43.0,
                "temperature": 20.87,
                "humidity": 82.0,
                "ph": 6.5,
                "rainfall": 202.93,
            }
        },
    )

    nitrogen: float = Field(
        ...,
        ge=0.0,
        le=500.0,
        allow_inf_nan=False,
        description="Nitrogen (N) content ratio in soil (>= 0).",
    )
    phosphorus: float = Field(
        ...,
        ge=0.0,
        le=500.0,
        allow_inf_nan=False,
        description="Phosphorus (P) content ratio in soil (>= 0).",
    )
    potassium: float = Field(
        ...,
        ge=0.0,
        le=500.0,
        allow_inf_nan=False,
        description="Potassium (K) content ratio in soil (>= 0).",
    )
    temperature: float = Field(
        ...,
        ge=-20.0,
        le=65.0,
        allow_inf_nan=False,
        description="Ambient temperature in degrees Celsius (-20 to 65).",
    )
    humidity: float = Field(
        ...,
        ge=0.0,
        le=100.0,
        allow_inf_nan=False,
        description="Relative humidity percentage (0 to 100).",
    )
    ph: float = Field(
        ...,
        ge=0.0,
        le=14.0,
        allow_inf_nan=False,
        description="Soil pH level (0 to 14).",
    )
    rainfall: float = Field(
        ...,
        ge=0.0,
        le=5000.0,
        allow_inf_nan=False,
        description="Rainfall in millimeters (>= 0).",
    )


class CropRecommendationCandidate(BaseModel):
    """Single crop prediction candidate with probability confidence."""

    crop: str = Field(..., description="Crop class label.")
    confidence: float = Field(
        ..., ge=0.0, le=1.0, description="Model probability score for this crop."
    )


class CropRecommendationResponse(BaseModel):
    """Response payload for crop recommendation inference."""

    success: bool = Field(default=True, description="True when prediction succeeded.")
    recommended_crop: str = Field(..., description="Highest-probability crop.")
    confidence: float = Field(
        ..., ge=0.0, le=1.0, description="Probability of the recommended crop."
    )
    top_3_recommendations: list[CropRecommendationCandidate] = Field(
        ..., description="Top 3 crop candidates ranked by model confidence."
    )
    model_version: str = Field(..., description="Version of the loaded ML model.")


class DatasetInfoSchema(BaseModel):
    """Dataset provenance, split sizes, and preprocessing metadata."""

    name: str
    author: str
    original_source: str
    download_mirror: str
    license: str
    total_rows: int
    train_rows: int
    test_rows: int
    num_classes: int
    class_distribution: dict[str, int]
    preprocessing_summary: dict[str, int]


class PerClassMetricSchema(BaseModel):
    """Precision, recall, F1-score, and support for one crop class."""

    precision: float
    recall: float
    f1_score: float
    support: int


class EvaluationMetricsSchema(BaseModel):
    """Held-out test evaluation metrics for the trained classifier."""

    accuracy: float
    precision_weighted: float
    recall_weighted: float
    f1_weighted: float
    precision_macro: float
    recall_macro: float
    f1_macro: float
    confusion_matrix_labels: list[str]
    confusion_matrix: list[list[int]]
    per_class_metrics: dict[str, PerClassMetricSchema]


class CropModelInfoResponse(BaseModel):
    """Model status, dataset details, evaluation metrics, and supported crops."""

    model_status: Literal["loaded", "unavailable"] = Field(
        ..., description="Whether the trained model artifact is loaded and ready."
    )
    model_name: str | None = None
    model_type: str | None = None
    model_version: str | None = None
    trained_at: str | None = None
    feature_columns: list[str] = Field(default_factory=list)
    supported_crops: list[str] = Field(default_factory=list)
    dataset_info: DatasetInfoSchema | None = None
    evaluation_metrics: EvaluationMetricsSchema | None = None
    message: str | None = None
