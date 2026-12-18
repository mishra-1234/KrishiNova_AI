"""Application configuration loaded from environment variables."""

from functools import lru_cache
import os
from pathlib import Path

from dotenv import load_dotenv
from pydantic import BaseModel, Field

BASE_DIR = Path(__file__).resolve().parent.parent.parent
load_dotenv(BASE_DIR / ".env")


def _parse_csv_env(var_name: str, default: list[str]) -> list[str]:
    """Parse a comma-separated environment variable into a stripped list."""
    raw_value = os.getenv(var_name)
    if not raw_value:
        return default
    return [item.strip() for item in raw_value.split(",") if item.strip()]


class Settings(BaseModel):
    """Runtime settings for the KrishiNova AI FastAPI microservice."""

    app_name: str = Field(
        default_factory=lambda: os.getenv("APP_NAME", "KrishiNova AI Service")
    )
    app_description: str = (
        "FastAPI microservice providing AI capabilities for the KrishiNova AI platform."
    )
    app_version: str = Field(default_factory=lambda: os.getenv("APP_VERSION", "0.1.0"))
    environment: str = Field(
        default_factory=lambda: os.getenv("ENVIRONMENT", "development")
    )
    debug: bool = Field(
        default_factory=lambda: os.getenv("DEBUG", "false").lower() == "true"
    )
    api_v1_prefix: str = "/api/v1"
    docs_url: str = "/docs"
    redoc_url: str = "/redoc"
    openapi_url: str = "/openapi.json"
    crop_model_path: Path = Field(
        default_factory=lambda: Path(
            os.getenv(
                "CROP_MODEL_PATH",
                str(
                    BASE_DIR
                    / "artifacts"
                    / "crop_recommendation"
                    / "crop_recommendation_model.joblib"
                ),
            )
        )
    )
    rice_model_path: Path = Field(
        default_factory=lambda: Path(
            os.getenv(
                "RICE_MODEL_PATH",
                str(
                    BASE_DIR
                    / "artifacts"
                    / "rice_disease_finetuning"
                    / "best_finetuned_model.pt"
                ),
            )
        )
    )
    rice_max_upload_bytes: int = 5 * 1024 * 1024  # 5 MiB / 5 MB upload cap
    rice_low_confidence_threshold: float = 0.65
    cors_origins: list[str] = Field(
        default_factory=lambda: _parse_csv_env(
            "CORS_ORIGINS",
            [
                "http://localhost:3000",
                "http://localhost:5173",
                "http://localhost:8080",
            ],
        )
    )


@lru_cache
def get_settings() -> Settings:
    """Return a cached application Settings instance."""
    return Settings()
