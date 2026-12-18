"""Memory-safe preprocessing, deduplication, pHash grouping, and splitting for RiceyLeafDisease."""

import argparse
from collections import Counter, defaultdict
import csv
from dataclasses import dataclass
import hashlib
import json
import os
from pathlib import Path
import random
import shutil
from typing import Any

import numpy as np
from PIL import Image, ImageOps
from scipy.fft import dctn

BASE_DIR = Path(__file__).resolve().parent.parent
DEFAULT_RAW_DIR = (
    BASE_DIR / "data" / "raw" / "rice_disease" / "original" / "Original Images"
)
DEFAULT_PROCESSED_DIR = BASE_DIR / "data" / "processed" / "rice_disease"
TARGET_IMAGE_SIZE: tuple[int, int] = (160, 160)
DEFAULT_PAD_COLOR: tuple[int, int, int] = (0, 0, 0)
DEFAULT_PHASH_THRESHOLD = 4
DEFAULT_RANDOM_SEED = 42
DEFAULT_MAX_RSS_MB = 2048.0

EXPECTED_CLASSES: tuple[str, ...] = (
    "Bacterial Leaf Blight",
    "Brown Spot",
    "Healthy Rice Leaf",
    "Leaf Blast",
    "Leaf scald",
    "Narrow Brown Leaf Spot",
    "Rice Hispa",
    "Sheath Blight",
)


@dataclass(frozen=True)
class RawImageRecord:
    """Metadata for a single original image file."""

    path: Path
    rel_path: str
    label: str
    sha256: str


@dataclass(frozen=True)
class CleanImageRecord:
    """Image retained after exact SHA-256 deduplication and conflict removal."""

    path: Path
    rel_path: str
    label: str
    sha256: str
    phash: int


@dataclass(frozen=True)
class GroupedImageRecord:
    """Retained image annotated with a near-duplicate cluster group_id."""

    path: Path
    rel_path: str
    label: str
    sha256: str
    phash: int
    group_id: int


@dataclass(frozen=True)
class ExactDedupResult:
    """Outputs and audit log of exact SHA-256 deduplication."""

    retained: list[RawImageRecord]
    excluded_within_class: list[dict[str, str]]
    excluded_cross_class: list[dict[str, Any]]


@dataclass(frozen=True)
class NearDupResult:
    """Outputs and group summary of perceptual hash clustering."""

    grouped_records: list[GroupedImageRecord]
    multi_image_groups: list[dict[str, Any]]
    total_groups: int


def get_process_memory_bytes() -> tuple[int, int]:
    """Return (current_rss_bytes, peak_rss_bytes) for the current process on Windows."""
    if os.name == "nt":
        import ctypes
        from ctypes import wintypes

        class PROCESS_MEMORY_COUNTERS(ctypes.Structure):
            _fields_ = [
                ("cb", wintypes.DWORD),
                ("PageFaultCount", wintypes.DWORD),
                ("PeakWorkingSetSize", ctypes.c_size_t),
                ("WorkingSetSize", ctypes.c_size_t),
                ("QuotaPeakPagedPoolUsage", ctypes.c_size_t),
                ("QuotaPagedPoolUsage", ctypes.c_size_t),
                ("QuotaPeakNonPagedPoolUsage", ctypes.c_size_t),
                ("QuotaNonPagedPoolUsage", ctypes.c_size_t),
                ("PagefileUsage", ctypes.c_size_t),
                ("PeakPagefileUsage", ctypes.c_size_t),
            ]

        kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)
        psapi = ctypes.WinDLL("psapi", use_last_error=True)
        kernel32.GetCurrentProcess.restype = wintypes.HANDLE
        psapi.GetProcessMemoryInfo.argtypes = [
            wintypes.HANDLE,
            ctypes.POINTER(PROCESS_MEMORY_COUNTERS),
            wintypes.DWORD,
        ]
        psapi.GetProcessMemoryInfo.restype = wintypes.BOOL

        counters = PROCESS_MEMORY_COUNTERS()
        counters.cb = ctypes.sizeof(PROCESS_MEMORY_COUNTERS)
        handle = kernel32.GetCurrentProcess()
        if psapi.GetProcessMemoryInfo(handle, ctypes.byref(counters), counters.cb):
            return int(counters.WorkingSetSize), int(counters.PeakWorkingSetSize)
    return 0, 0


def check_memory_guard(max_rss_mb: float) -> tuple[float, float]:
    """Check current RSS against safety cap; return (current_mb, peak_mb)."""
    rss_bytes, peak_bytes = get_process_memory_bytes()
    current_mb = rss_bytes / (1024 * 1024)
    peak_mb = peak_bytes / (1024 * 1024)
    if max_rss_mb > 0 and current_mb > max_rss_mb:
        raise MemoryError(
            f"Process RSS ({current_mb:.1f} MiB) exceeded safety limit "
            f"({max_rss_mb:.1f} MiB). Aborting preprocessing safely."
        )
    return current_mb, peak_mb


def compute_sha256(file_path: Path, chunk_size: int = 262144) -> str:
    """Compute SHA-256 hex digest using bounded streaming reads."""
    digest = hashlib.sha256()
    with file_path.open("rb") as f:
        for chunk in iter(lambda: f.read(chunk_size), b""):
            digest.update(chunk)
    return digest.hexdigest()


def compute_phash(image: Image.Image) -> int:
    """Compute a 63-bit DCT perceptual hash (excluding DC term) from an upright image."""
    gray = image.convert("L").resize((32, 32), Image.Resampling.LANCZOS)
    arr = np.asarray(gray, dtype=np.float32)
    dct_low = dctn(arr, type=2, norm="ortho")[:8, :8]
    ac_coeffs = dct_low.reshape(-1)[1:]
    median_val = float(np.median(ac_coeffs))
    bits = ac_coeffs > median_val
    phash_val = 0
    for bit in bits:
        phash_val = (phash_val << 1) | int(bool(bit))
    return phash_val


def preprocess_image_to_rgb_padded(
    image: Image.Image,
    target_size: tuple[int, int] = TARGET_IMAGE_SIZE,
    pad_color: tuple[int, int, int] = DEFAULT_PAD_COLOR,
) -> Image.Image:
    """Correct EXIF orientation, convert to RGB, and aspect-preserve resize with padding."""
    transposed = ImageOps.exif_transpose(image)
    rgb = transposed.convert("RGB")
    return ImageOps.pad(
        rgb,
        target_size,
        method=Image.Resampling.LANCZOS,
        color=pad_color,
        centering=(0.5, 0.5),
    )


def scan_raw_dataset(raw_dir: Path) -> list[RawImageRecord]:
    """Scan class folders in raw_dir one file at a time without loading images."""
    if not raw_dir.is_dir():
        raise FileNotFoundError(f"Raw dataset directory not found: {raw_dir}")

    records: list[RawImageRecord] = []
    class_dirs = sorted(p for p in raw_dir.iterdir() if p.is_dir())
    if not class_dirs:
        raise ValueError(f"No class subdirectories found under: {raw_dir}")

    for class_dir in class_dirs:
        label = class_dir.name
        for file_path in sorted(class_dir.iterdir()):
            if not file_path.is_file():
                continue
            rel_path = file_path.relative_to(raw_dir).as_posix()
            records.append(
                RawImageRecord(
                    path=file_path,
                    rel_path=rel_path,
                    label=label,
                    sha256=compute_sha256(file_path),
                )
            )
    return records


def deduplicate_exact_hashes(raw_records: list[RawImageRecord]) -> ExactDedupResult:
    """Keep 1 copy of within-class SHA-256 duplicates and exclude all cross-class conflicts."""
    by_hash: dict[str, list[RawImageRecord]] = defaultdict(list)
    for rec in sorted(raw_records, key=lambda r: r.rel_path):
        by_hash[rec.sha256].append(rec)

    retained: list[RawImageRecord] = []
    excluded_within_class: list[dict[str, str]] = []
    excluded_cross_class: list[dict[str, Any]] = []

    for sha, items in sorted(by_hash.items()):
        classes = sorted({item.label for item in items})
        if len(classes) > 1:
            excluded_cross_class.append(
                {
                    "sha256": sha,
                    "classes": classes,
                    "reason": "Cross-class exact SHA-256 duplicate (ambiguous label).",
                    "excluded_files": [
                        {"label": item.label, "rel_path": item.rel_path}
                        for item in items
                    ],
                }
            )
            continue

        canonical = items[0]
        retained.append(canonical)
        for dup in items[1:]:
            excluded_within_class.append(
                {
                    "sha256": sha,
                    "label": dup.label,
                    "kept_rel_path": canonical.rel_path,
                    "excluded_rel_path": dup.rel_path,
                    "reason": "Exact within-class SHA-256 duplicate.",
                }
            )

    retained.sort(key=lambda r: r.rel_path)
    return ExactDedupResult(
        retained=retained,
        excluded_within_class=excluded_within_class,
        excluded_cross_class=excluded_cross_class,
    )


def compute_phashes_sequentially(
    records: list[RawImageRecord],
    max_rss_mb: float = DEFAULT_MAX_RSS_MB,
) -> tuple[list[CleanImageRecord], float]:
    """Open each image individually, correct EXIF orientation, and compute its pHash."""
    cleaned: list[CleanImageRecord] = []
    peak_mb = 0.0

    for idx, rec in enumerate(records, start=1):
        with Image.open(rec.path) as img:
            transposed = ImageOps.exif_transpose(img)
            phash_val = compute_phash(transposed)
        cleaned.append(
            CleanImageRecord(
                path=rec.path,
                rel_path=rec.rel_path,
                label=rec.label,
                sha256=rec.sha256,
                phash=phash_val,
            )
        )
        if idx % 100 == 0 or idx == len(records):
            _, current_peak = check_memory_guard(max_rss_mb)
            peak_mb = max(peak_mb, current_peak)

    return cleaned, peak_mb


def cluster_near_duplicates(
    records: list[CleanImageRecord],
    phash_threshold: int = DEFAULT_PHASH_THRESHOLD,
) -> NearDupResult:
    """Group perceptual near-duplicates via Hamming distance without deleting images."""
    n = len(records)
    if n == 0:
        return NearDupResult(grouped_records=[], multi_image_groups=[], total_groups=0)

    parent = list(range(n))

    def find(x: int) -> int:
        while parent[x] != x:
            parent[x] = parent[parent[x]]
            x = parent[x]
        return x

    def union(a: int, b: int) -> None:
        ra, rb = find(a), find(b)
        if ra != rb:
            if ra < rb:
                parent[rb] = ra
            else:
                parent[ra] = rb

    hashes = np.array([r.phash for r in records], dtype=np.uint64)
    for i in range(n - 1):
        dists = np.bitwise_count(np.bitwise_xor(hashes[i], hashes[i + 1 :]))
        matches = np.where(dists <= phash_threshold)[0]
        for offset in matches:
            union(i, i + 1 + int(offset))

    root_to_indices: dict[int, list[int]] = defaultdict(list)
    for idx in range(n):
        root_to_indices[find(idx)].append(idx)

    ordered_roots = sorted(root_to_indices.keys())
    root_to_group_id = {root: gid for gid, root in enumerate(ordered_roots)}

    grouped_records = [
        GroupedImageRecord(
            path=rec.path,
            rel_path=rec.rel_path,
            label=rec.label,
            sha256=rec.sha256,
            phash=rec.phash,
            group_id=root_to_group_id[find(idx)],
        )
        for idx, rec in enumerate(records)
    ]

    multi_image_groups: list[dict[str, Any]] = []
    for root in ordered_roots:
        indices = root_to_indices[root]
        if len(indices) > 1:
            members = [records[i] for i in indices]
            multi_image_groups.append(
                {
                    "group_id": root_to_group_id[root],
                    "size": len(members),
                    "classes": sorted({m.label for m in members}),
                    "files": [m.rel_path for m in members],
                }
            )

    return NearDupResult(
        grouped_records=grouped_records,
        multi_image_groups=multi_image_groups,
        total_groups=len(ordered_roots),
    )


def split_groups_stratified(
    records: list[GroupedImageRecord],
    train_ratio: float = 0.70,
    val_ratio: float = 0.15,
    test_ratio: float = 0.15,
    seed: int = DEFAULT_RANDOM_SEED,
) -> dict[str, list[GroupedImageRecord]]:
    """Assign each near-duplicate group to train/validation/test with per-class stratification."""
    if abs((train_ratio + val_ratio + test_ratio) - 1.0) > 1e-6:
        raise ValueError("Split ratios must sum to 1.0.")

    groups: dict[int, list[GroupedImageRecord]] = defaultdict(list)
    for rec in records:
        groups[rec.group_id].append(rec)

    class_totals = Counter(rec.label for rec in records)
    ratios = {"train": train_ratio, "validation": val_ratio, "test": test_ratio}
    targets = {
        split_name: {
            cls_name: total * ratio for cls_name, total in class_totals.items()
        }
        for split_name, ratio in ratios.items()
    }

    rng = random.Random(seed)
    group_entries = list(groups.items())
    rng.shuffle(group_entries)
    # Place larger multi-image groups first so remaining singletons balance exact ratios.
    group_entries.sort(key=lambda item: len(item[1]), reverse=True)

    split_counts: dict[str, Counter[str]] = {
        "train": Counter(),
        "validation": Counter(),
        "test": Counter(),
    }
    split_records: dict[str, list[GroupedImageRecord]] = {
        "train": [],
        "validation": [],
        "test": [],
    }
    split_order = ("train", "validation", "test")

    for _gid, members in group_entries:
        group_cls_counts = Counter(m.label for m in members)

        def score_split(split_name: str) -> tuple[float, float, float]:
            # Prefer splits that currently lack a class present in this group (when target >= 1),
            # then minimize post-assignment squared error against target per-class counts.
            missing_bonus = 0.0
            sse_delta = 0.0
            for cls_name, add_cnt in group_cls_counts.items():
                current = split_counts[split_name][cls_name]
                target = targets[split_name][cls_name]
                if current == 0 and target >= 0.5:
                    missing_bonus -= 100.0
                before_err = (current - target) ** 2
                after_err = (current + add_cnt - target) ** 2
                # Normalize by class total so minority classes weigh equally.
                denom = max(1.0, float(class_totals[cls_name]))
                sse_delta += (after_err - before_err) / denom
            total_ratio_err = abs(
                (len(split_records[split_name]) + len(members))
                - len(records) * ratios[split_name]
            )
            return (missing_bonus, round(sse_delta, 9), total_ratio_err)

        best_split = min(split_order, key=score_split)
        split_records[best_split].extend(members)
        split_counts[best_split].update(group_cls_counts)

    for split_name in split_order:
        split_records[split_name].sort(key=lambda r: r.rel_path)

    return split_records


def _unique_output_path(dest_dir: Path, source_path: Path) -> Path:
    """Create a collision-free .jpg output path inside dest_dir."""
    stem = source_path.stem
    candidate = dest_dir / f"{stem}.jpg"
    suffix_idx = 1
    while candidate.exists():
        candidate = dest_dir / f"{stem}_{suffix_idx}.jpg"
        suffix_idx += 1
    return candidate


def export_processed_splits(
    split_records: dict[str, list[GroupedImageRecord]],
    output_dir: Path,
    project_root: Path = BASE_DIR,
    target_size: tuple[int, int] = TARGET_IMAGE_SIZE,
    max_rss_mb: float = DEFAULT_MAX_RSS_MB,
) -> tuple[dict[str, list[dict[str, str]]], float]:
    """Resize/pad one image at a time, save JPEGs to split folders, and write CSV manifests."""
    # Guard against accidentally deleting raw data.
    if output_dir.resolve() == DEFAULT_RAW_DIR.resolve():
        raise ValueError("Output directory must not point to raw dataset directory.")

    for split_name in ("train", "validation", "test"):
        split_dir = output_dir / split_name
        if split_dir.exists():
            shutil.rmtree(split_dir)
        split_dir.mkdir(parents=True, exist_ok=True)

    csv_rows_by_split: dict[str, list[dict[str, str]]] = {
        "train": [],
        "validation": [],
        "test": [],
    }
    peak_mb = 0.0
    processed_count = 0

    for split_name in ("train", "validation", "test"):
        for rec in split_records[split_name]:
            class_out_dir = output_dir / split_name / rec.label
            class_out_dir.mkdir(parents=True, exist_ok=True)
            out_path = _unique_output_path(class_out_dir, rec.path)

            with Image.open(rec.path) as img:
                processed_img = preprocess_image_to_rgb_padded(
                    img, target_size=target_size, pad_color=DEFAULT_PAD_COLOR
                )
                processed_img.save(
                    out_path, format="JPEG", quality=92, optimize=True
                )

            try:
                rel_out = out_path.relative_to(project_root).as_posix()
            except ValueError:
                rel_out = out_path.as_posix()

            csv_rows_by_split[split_name].append(
                {
                    "image_path": rel_out,
                    "label": rec.label,
                    "split": split_name,
                }
            )
            processed_count += 1
            if processed_count % 100 == 0:
                _, current_peak = check_memory_guard(max_rss_mb)
                peak_mb = max(peak_mb, current_peak)

        csv_path = output_dir / f"{split_name}.csv"
        with csv_path.open("w", newline="", encoding="utf-8") as f:
            writer = csv.DictWriter(f, fieldnames=["image_path", "label", "split"])
            writer.writeheader()
            writer.writerows(csv_rows_by_split[split_name])

    _, final_peak = check_memory_guard(max_rss_mb)
    peak_mb = max(peak_mb, final_peak)
    return csv_rows_by_split, peak_mb


def run_rice_preprocessing(
    raw_dir: Path = DEFAULT_RAW_DIR,
    output_dir: Path = DEFAULT_PROCESSED_DIR,
    project_root: Path = BASE_DIR,
    target_size: tuple[int, int] = TARGET_IMAGE_SIZE,
    phash_threshold: int = DEFAULT_PHASH_THRESHOLD,
    seed: int = DEFAULT_RANDOM_SEED,
    max_rss_mb: float = DEFAULT_MAX_RSS_MB,
) -> dict[str, Any]:
    """Run the full CPU-safe rice leaf preprocessing and stratified group split pipeline."""
    raw_records = scan_raw_dataset(raw_dir)
    raw_class_counts = dict(sorted(Counter(r.label for r in raw_records).items()))

    dedup_res = deduplicate_exact_hashes(raw_records)
    clean_records, phash_peak_mb = compute_phashes_sequentially(
        dedup_res.retained, max_rss_mb=max_rss_mb
    )
    near_dup_res = cluster_near_duplicates(
        clean_records, phash_threshold=phash_threshold
    )

    split_records = split_groups_stratified(
        near_dup_res.grouped_records,
        train_ratio=0.70,
        val_ratio=0.15,
        test_ratio=0.15,
        seed=seed,
    )

    # Verify zero group leakage across splits.
    train_groups = {r.group_id for r in split_records["train"]}
    val_groups = {r.group_id for r in split_records["validation"]}
    test_groups = {r.group_id for r in split_records["test"]}
    assert train_groups.isdisjoint(val_groups)
    assert train_groups.isdisjoint(test_groups)
    assert val_groups.isdisjoint(test_groups)

    csv_rows, export_peak_mb = export_processed_splits(
        split_records=split_records,
        output_dir=output_dir,
        project_root=project_root,
        target_size=target_size,
        max_rss_mb=max_rss_mb,
    )

    peak_memory_mb = round(max(phash_peak_mb, export_peak_mb), 2)
    retained_class_counts = dict(
        sorted(Counter(r.label for r in near_dup_res.grouped_records).items())
    )
    split_class_counts = {
        split_name: dict(sorted(Counter(r.label for r in items).items()))
        for split_name, items in split_records.items()
    }
    split_totals = {split_name: len(items) for split_name, items in csv_rows.items()}

    summary = {
        "raw_dir": str(raw_dir),
        "output_dir": str(output_dir),
        "random_seed": seed,
        "phash_threshold": phash_threshold,
        "target_image_size": list(target_size),
        "output_format": "JPEG",
        "color_mode": "RGB",
        "original_image_count": len(raw_records),
        "retained_image_count": len(near_dup_res.grouped_records),
        "raw_class_counts": raw_class_counts,
        "retained_class_counts": retained_class_counts,
        "exact_within_class_exclusions_count": len(dedup_res.excluded_within_class),
        "exact_within_class_exclusions": dedup_res.excluded_within_class,
        "cross_class_conflict_exclusions_count": sum(
            len(item["excluded_files"]) for item in dedup_res.excluded_cross_class
        ),
        "cross_class_conflict_groups": dedup_res.excluded_cross_class,
        "near_duplicate_multi_groups_count": len(near_dup_res.multi_image_groups),
        "near_duplicate_images_in_multi_groups": sum(
            g["size"] for g in near_dup_res.multi_image_groups
        ),
        "near_duplicate_total_groups": near_dup_res.total_groups,
        "near_duplicate_groups": near_dup_res.multi_image_groups,
        "split_totals": split_totals,
        "split_class_counts": split_class_counts,
        "peak_memory_mb": peak_memory_mb,
    }

    output_dir.mkdir(parents=True, exist_ok=True)
    summary_path = output_dir / "preprocessing_summary.json"
    summary_path.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    return summary


def _build_arg_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Preprocess RiceyLeafDisease originals into 160x160 RGB JPEGs and splits."
    )
    parser.add_argument("--raw-dir", type=Path, default=DEFAULT_RAW_DIR)
    parser.add_argument("--output-dir", type=Path, default=DEFAULT_PROCESSED_DIR)
    parser.add_argument("--phash-threshold", type=int, default=DEFAULT_PHASH_THRESHOLD)
    parser.add_argument("--seed", type=int, default=DEFAULT_RANDOM_SEED)
    parser.add_argument("--max-rss-mb", type=float, default=DEFAULT_MAX_RSS_MB)
    return parser


def main() -> None:
    args = _build_arg_parser().parse_args()
    summary = run_rice_preprocessing(
        raw_dir=args.raw_dir,
        output_dir=args.output_dir,
        phash_threshold=args.phash_threshold,
        seed=args.seed,
        max_rss_mb=args.max_rss_mb,
    )
    print(f"Original images:  {summary['original_image_count']}")
    print(f"Retained images:  {summary['retained_image_count']}")
    print(f"Within-class dup exclusions: {summary['exact_within_class_exclusions_count']}")
    print(f"Cross-class conflict exclusions: {summary['cross_class_conflict_exclusions_count']}")
    print(f"Near-dup groups:  {summary['near_duplicate_multi_groups_count']}")
    print(f"Split totals:     {summary['split_totals']}")
    print(f"Peak RSS memory:  {summary['peak_memory_mb']} MiB")


if __name__ == "__main__":
    main()
