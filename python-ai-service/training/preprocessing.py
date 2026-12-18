"""Dataset loading, validation, cleaning, and stratified splitting utilities."""

from dataclasses import dataclass
from pathlib import Path
from typing import Any

import numpy as np
import pandas as pd
from sklearn.model_selection import train_test_split

REQUIRED_FEATURE_COLUMNS: tuple[str, ...] = (
    "N",
    "P",
    "K",
    "temperature",
    "humidity",
    "ph",
    "rainfall",
)
TARGET_COLUMN: str = "label"
REQUIRED_COLUMNS: tuple[str, ...] = (*REQUIRED_FEATURE_COLUMNS, TARGET_COLUMN)

DATASET_SOURCE_INFO: dict[str, str] = {
    "name": "Crop Recommendation Dataset",
    "author": "Atharva Ingle",
    "original_source": "https://www.kaggle.com/datasets/atharvaingle/crop-recommendation-dataset",
    "download_mirror": "https://raw.githubusercontent.com/gabbygab1233/Crop-Recommender/main/Crop_recommendation.csv",
    "license": "Apache-2.0",
}


@dataclass(frozen=True)
class PreprocessedCropData:
    """Container for strictly separated training and held-out test splits."""

    X_train: pd.DataFrame
    X_test: pd.DataFrame
    y_train: pd.Series
    y_test: pd.Series
    feature_columns: list[str]
    supported_crops: list[str]
    class_distribution: dict[str, int]
    preprocessing_summary: dict[str, int]


def load_and_validate_dataset(csv_path: Path) -> pd.DataFrame:
    """Load the crop CSV dataset and verify that all required columns exist."""
    if not csv_path.exists():
        raise FileNotFoundError(
            f"Crop recommendation dataset not found at '{csv_path}'. "
            "Download the genuine dataset before running training."
        )

    df = pd.read_csv(csv_path)
    missing_columns = [col for col in REQUIRED_COLUMNS if col not in df.columns]
    if missing_columns:
        raise ValueError(
            f"Dataset is missing required columns: {missing_columns}. "
            f"Found columns: {list(df.columns)}"
        )

    return df.loc[:, list(REQUIRED_COLUMNS)].copy()


def clean_crop_dataset(df: pd.DataFrame) -> tuple[pd.DataFrame, dict[str, int]]:
    """Coerce types, remove missing/non-finite/out-of-range rows, and deduplicate."""
    initial_rows = int(len(df))
    cleaned = df.copy()

    for col in REQUIRED_FEATURE_COLUMNS:
        cleaned[col] = pd.to_numeric(cleaned[col], errors="coerce")

    cleaned[TARGET_COLUMN] = (
        cleaned[TARGET_COLUMN]
        .astype("string")
        .str.strip()
        .replace("", pd.NA)
    )

    # Remove rows containing missing or non-finite values.
    feature_matrix = cleaned.loc[:, list(REQUIRED_FEATURE_COLUMNS)].to_numpy(dtype=float)
    finite_mask = np.isfinite(feature_matrix).all(axis=1)
    valid_target_mask = cleaned[TARGET_COLUMN].notna().to_numpy()
    cleaned = cleaned.loc[finite_mask & valid_target_mask].copy()
    after_missing_rows = int(len(cleaned))
    dropped_missing_or_non_finite = initial_rows - after_missing_rows

    # Remove physically invalid measurements without using global dataset statistics.
    valid_range_mask = (
        (cleaned["N"] >= 0)
        & (cleaned["P"] >= 0)
        & (cleaned["K"] >= 0)
        & (cleaned["humidity"] >= 0)
        & (cleaned["humidity"] <= 100)
        & (cleaned["ph"] >= 0)
        & (cleaned["ph"] <= 14)
        & (cleaned["rainfall"] >= 0)
    )
    cleaned = cleaned.loc[valid_range_mask].copy()
    after_range_rows = int(len(cleaned))
    dropped_invalid_range = after_missing_rows - after_range_rows

    # Drop exact duplicates before train/test split to prevent cross-split leakage.
    cleaned = cleaned.drop_duplicates().reset_index(drop=True)
    final_rows = int(len(cleaned))
    dropped_duplicates = after_range_rows - final_rows

    if final_rows == 0:
        raise ValueError("No valid rows remain after dataset preprocessing.")

    cleaned[TARGET_COLUMN] = cleaned[TARGET_COLUMN].astype(str)

    summary = {
        "initial_rows": initial_rows,
        "dropped_missing_or_non_finite": dropped_missing_or_non_finite,
        "dropped_invalid_range": dropped_invalid_range,
        "dropped_duplicates": dropped_duplicates,
        "final_rows": final_rows,
    }
    return cleaned, summary


def split_crop_dataset(
    df: pd.DataFrame,
    preprocessing_summary: dict[str, int],
    test_size: float = 0.2,
    random_state: int = 42,
) -> PreprocessedCropData:
    """Validate class distribution and split features/target using stratification."""
    if not 0.0 < test_size < 1.0:
        raise ValueError(f"test_size must be between 0 and 1, got {test_size}.")

    class_counts = df[TARGET_COLUMN].value_counts().sort_index()
    if len(class_counts) < 2:
        raise ValueError("Dataset must contain at least two distinct crop classes.")

    too_small = class_counts[class_counts < 2]
    if not too_small.empty:
        raise ValueError(
            "Every crop class must have at least 2 samples for stratified splitting. "
            f"Insufficient samples for: {too_small.to_dict()}"
        )

    X = df.loc[:, list(REQUIRED_FEATURE_COLUMNS)].copy()
    y = df[TARGET_COLUMN].copy()

    X_train, X_test, y_train, y_test = train_test_split(
        X,
        y,
        test_size=test_size,
        stratify=y,
        random_state=random_state,
    )

    supported_crops = sorted(class_counts.index.astype(str).tolist())
    class_distribution = {str(k): int(v) for k, v in class_counts.items()}

    return PreprocessedCropData(
        X_train=X_train,
        X_test=X_test,
        y_train=y_train,
        y_test=y_test,
        feature_columns=list(REQUIRED_FEATURE_COLUMNS),
        supported_crops=supported_crops,
        class_distribution=class_distribution,
        preprocessing_summary=preprocessing_summary,
    )
