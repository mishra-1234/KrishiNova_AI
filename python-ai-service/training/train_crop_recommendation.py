"""Train and evaluate the RandomForest crop recommendation model."""

import argparse
from datetime import datetime, timezone
import json
from pathlib import Path
from typing import Any

import joblib
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import (
    accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
    precision_score,
    recall_score,
)

from training.preprocessing import (
    DATASET_SOURCE_INFO,
    clean_crop_dataset,
    load_and_validate_dataset,
    split_crop_dataset,
)

BASE_DIR = Path(__file__).resolve().parent.parent
DEFAULT_DATA_PATH = BASE_DIR / "data" / "raw" / "Crop_recommendation.csv"
DEFAULT_OUTPUT_DIR = BASE_DIR / "artifacts" / "crop_recommendation"
DEFAULT_MODEL_FILENAME = "crop_recommendation_model.joblib"
DEFAULT_METADATA_FILENAME = "crop_recommendation_metadata.json"
DEFAULT_MODEL_VERSION = "1.0.0"


def evaluate_classifier(
    model: RandomForestClassifier,
    X_test: Any,
    y_test: Any,
    labels: list[str],
) -> dict[str, Any]:
    """Compute held-out test metrics without touching training data."""
    y_pred = model.predict(X_test)
    report = classification_report(
        y_test,
        y_pred,
        labels=labels,
        output_dict=True,
        zero_division=0,
    )
    cm = confusion_matrix(y_test, y_pred, labels=labels)

    per_class = {
        label: {
            "precision": round(float(report[label]["precision"]), 4),
            "recall": round(float(report[label]["recall"]), 4),
            "f1_score": round(float(report[label]["f1-score"]), 4),
            "support": int(report[label]["support"]),
        }
        for label in labels
    }

    return {
        "accuracy": round(float(accuracy_score(y_test, y_pred)), 4),
        "precision_weighted": round(
            float(precision_score(y_test, y_pred, average="weighted", zero_division=0)),
            4,
        ),
        "recall_weighted": round(
            float(recall_score(y_test, y_pred, average="weighted", zero_division=0)),
            4,
        ),
        "f1_weighted": round(
            float(f1_score(y_test, y_pred, average="weighted", zero_division=0)),
            4,
        ),
        "precision_macro": round(
            float(precision_score(y_test, y_pred, average="macro", zero_division=0)),
            4,
        ),
        "recall_macro": round(
            float(recall_score(y_test, y_pred, average="macro", zero_division=0)),
            4,
        ),
        "f1_macro": round(
            float(f1_score(y_test, y_pred, average="macro", zero_division=0)),
            4,
        ),
        "confusion_matrix_labels": labels,
        "confusion_matrix": cm.tolist(),
        "per_class_metrics": per_class,
    }


def train_and_save_model(
    data_path: Path = DEFAULT_DATA_PATH,
    output_dir: Path = DEFAULT_OUTPUT_DIR,
    model_filename: str = DEFAULT_MODEL_FILENAME,
    metadata_filename: str = DEFAULT_METADATA_FILENAME,
    model_version: str = DEFAULT_MODEL_VERSION,
    test_size: float = 0.2,
    random_state: int = 42,
    n_estimators: int = 100,
    max_depth: int | None = 16,
) -> dict[str, Any]:
    """Run preprocessing, stratified split, RandomForest training, evaluation, and saving."""
    raw_df = load_and_validate_dataset(data_path)
    cleaned_df, preprocessing_summary = clean_crop_dataset(raw_df)
    split_data = split_crop_dataset(
        cleaned_df,
        preprocessing_summary=preprocessing_summary,
        test_size=test_size,
        random_state=random_state,
    )

    classifier = RandomForestClassifier(
        n_estimators=n_estimators,
        max_depth=max_depth,
        random_state=random_state,
        n_jobs=1,
    )
    classifier.fit(split_data.X_train, split_data.y_train)

    evaluation_metrics = evaluate_classifier(
        classifier,
        split_data.X_test,
        split_data.y_test,
        labels=split_data.supported_crops,
    )

    trained_at = datetime.now(timezone.utc).isoformat()
    metadata: dict[str, Any] = {
        "model_name": "KrishiNova Crop Recommendation RandomForest",
        "model_type": "RandomForestClassifier",
        "model_version": model_version,
        "trained_at": trained_at,
        "feature_columns": split_data.feature_columns,
        "supported_crops": split_data.supported_crops,
        "training_config": {
            "n_estimators": n_estimators,
            "max_depth": max_depth,
            "test_size": test_size,
            "random_state": random_state,
            "stratified": True,
        },
        "dataset_info": {
            **DATASET_SOURCE_INFO,
            "total_rows": split_data.preprocessing_summary["final_rows"],
            "train_rows": int(len(split_data.X_train)),
            "test_rows": int(len(split_data.X_test)),
            "num_classes": len(split_data.supported_crops),
            "class_distribution": split_data.class_distribution,
            "preprocessing_summary": split_data.preprocessing_summary,
        },
        "evaluation_metrics": evaluation_metrics,
    }

    output_dir.mkdir(parents=True, exist_ok=True)
    model_path = output_dir / model_filename
    metadata_path = output_dir / metadata_filename

    artifact_bundle = {
        "model": classifier,
        "feature_columns": split_data.feature_columns,
        "supported_crops": split_data.supported_crops,
        "metadata": metadata,
    }
    joblib.dump(artifact_bundle, model_path, compress=3)
    metadata_path.write_text(json.dumps(metadata, indent=2), encoding="utf-8")

    return {
        "model_path": str(model_path),
        "metadata_path": str(metadata_path),
        "metadata": metadata,
    }


def _build_arg_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Train and evaluate the KrishiNova RandomForest crop recommendation model."
    )
    parser.add_argument("--data-path", type=Path, default=DEFAULT_DATA_PATH)
    parser.add_argument("--output-dir", type=Path, default=DEFAULT_OUTPUT_DIR)
    parser.add_argument("--model-version", type=str, default=DEFAULT_MODEL_VERSION)
    parser.add_argument("--test-size", type=float, default=0.2)
    parser.add_argument("--random-state", type=int, default=42)
    parser.add_argument("--n-estimators", type=int, default=100)
    parser.add_argument("--max-depth", type=int, default=16)
    return parser


def main() -> None:
    args = _build_arg_parser().parse_args()
    result = train_and_save_model(
        data_path=args.data_path,
        output_dir=args.output_dir,
        model_version=args.model_version,
        test_size=args.test_size,
        random_state=args.random_state,
        n_estimators=args.n_estimators,
        max_depth=args.max_depth,
    )
    metrics = result["metadata"]["evaluation_metrics"]
    dataset = result["metadata"]["dataset_info"]
    print(f"Model saved to: {result['model_path']}")
    print(f"Metadata saved to: {result['metadata_path']}")
    print(
        f"Dataset: {dataset['total_rows']} rows "
        f"(train={dataset['train_rows']}, test={dataset['test_rows']}, "
        f"classes={dataset['num_classes']})"
    )
    print(f"Accuracy:           {metrics['accuracy']:.4f}")
    print(f"Precision (weighted): {metrics['precision_weighted']:.4f}")
    print(f"Recall (weighted):    {metrics['recall_weighted']:.4f}")
    print(f"F1-Score (weighted):  {metrics['f1_weighted']:.4f}")


if __name__ == "__main__":
    main()
