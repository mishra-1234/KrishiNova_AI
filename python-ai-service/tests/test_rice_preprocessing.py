"""Unit and integration tests for RiceyLeafDisease preprocessing and splitting."""

import csv
from pathlib import Path

from PIL import Image, ImageDraw

from training.rice_preprocessing import (
    CleanImageRecord,
    GroupedImageRecord,
    RawImageRecord,
    cluster_near_duplicates,
    compute_phash,
    deduplicate_exact_hashes,
    preprocess_image_to_rgb_padded,
    run_rice_preprocessing,
    split_groups_stratified,
)


def _make_patterned_image(width: int, height: int, seed_offset: int = 0) -> Image.Image:
    """Create a deterministic non-uniform RGB image for testing."""
    img = Image.new("RGB", (width, height), (30, 120 + seed_offset * 10, 40))
    draw = ImageDraw.Draw(img)
    draw.rectangle(
        [width // 6, height // 6, width // 2, height // 2],
        fill=(200, 60 + seed_offset * 15, 50),
    )
    draw.ellipse(
        [width // 2, height // 2, width - 5, height - 5],
        fill=(240, 210, 70 + seed_offset * 10),
    )
    return img


def test_exif_orientation_correction_before_resizing(tmp_path: Path) -> None:
    """Verify EXIF Orientation=6 (90 deg CW) transposes landscape 100x50 into portrait 80x160."""
    img = Image.new("RGB", (100, 50), (40, 160, 40))
    exif = img.getexif()
    exif[274] = 6  # Orientation: Rotate 90 CW (visual shape becomes 50w x 100h)

    src_path = tmp_path / "rotated.jpg"
    img.save(src_path, format="JPEG", exif=exif)

    with Image.open(src_path) as loaded:
        out = preprocess_image_to_rgb_padded(loaded, target_size=(160, 160))

    assert out.size == (160, 160)
    assert out.mode == "RGB"
    # Visual 50x100 scaled to 80x160 centered inside 160x160 -> left/right padded black, top/bottom green.
    assert out.getpixel((5, 80)) == (0, 0, 0)
    assert out.getpixel((154, 80)) == (0, 0, 0)
    assert out.getpixel((80, 5))[1] > 100
    assert out.getpixel((80, 154))[1] > 100


def test_resizing_aspect_padding_and_rgb_conversion() -> None:
    """Verify RGBA/grayscale conversion to RGB and consistent aspect-ratio padding."""
    rgba_img = Image.new("RGBA", (320, 160), (50, 180, 90, 255))
    out_rgb = preprocess_image_to_rgb_padded(rgba_img, target_size=(160, 160))
    assert out_rgb.size == (160, 160)
    assert out_rgb.mode == "RGB"
    # 320x160 scaled to 160x80 -> top/bottom 40px black bars, center green.
    assert out_rgb.getpixel((80, 10)) == (0, 0, 0)
    assert out_rgb.getpixel((80, 150)) == (0, 0, 0)
    assert out_rgb.getpixel((80, 80))[1] > 140

    gray_img = Image.new("L", (160, 160), 128)
    out_gray = preprocess_image_to_rgb_padded(gray_img, target_size=(160, 160))
    assert out_gray.mode == "RGB"
    assert out_gray.size == (160, 160)


def test_exact_within_class_and_cross_class_duplicate_exclusion(tmp_path: Path) -> None:
    """Verify within-class duplicates keep 1 copy and cross-class conflicts drop all copies."""
    records = [
        RawImageRecord(tmp_path / "a1.jpg", "Leaf Blast/a1.jpg", "Leaf Blast", "hash_within"),
        RawImageRecord(tmp_path / "a2.jpg", "Leaf Blast/a2.jpg", "Leaf Blast", "hash_within"),
        RawImageRecord(tmp_path / "b1.jpg", "Leaf Blast/b1.jpg", "Leaf Blast", "hash_conflict"),
        RawImageRecord(tmp_path / "c1.jpg", "Brown Spot/c1.jpg", "Brown Spot", "hash_conflict"),
        RawImageRecord(tmp_path / "u1.jpg", "Healthy Rice Leaf/u1.jpg", "Healthy Rice Leaf", "hash_unique"),
    ]
    res = deduplicate_exact_hashes(records)
    retained_paths = [r.rel_path for r in res.retained]

    assert retained_paths == ["Healthy Rice Leaf/u1.jpg", "Leaf Blast/a1.jpg"]
    assert len(res.excluded_within_class) == 1
    assert res.excluded_within_class[0]["excluded_rel_path"] == "Leaf Blast/a2.jpg"
    assert len(res.excluded_cross_class) == 1
    assert res.excluded_cross_class[0]["sha256"] == "hash_conflict"


def test_split_reproducibility_and_no_group_leakage(tmp_path: Path) -> None:
    """Verify seed=42 reproducibility, disjoint near-dup groups, and class presence."""
    grouped: list[GroupedImageRecord] = []
    classes = ["Leaf Blast", "Brown Spot", "Healthy Rice Leaf"]
    gid = 0
    for cls_idx, cls_name in enumerate(classes):
        # One near-duplicate group of size 3 + 17 singleton groups = 20 images per class.
        for member_idx in range(3):
            grouped.append(
                GroupedImageRecord(
                    path=tmp_path / f"{cls_idx}_grp_{member_idx}.jpg",
                    rel_path=f"{cls_name}/grp_{member_idx}.jpg",
                    label=cls_name,
                    sha256=f"sha_{cls_idx}_grp_{member_idx}",
                    phash=100 + cls_idx,
                    group_id=gid,
                )
            )
        gid += 1
        for s_idx in range(17):
            grouped.append(
                GroupedImageRecord(
                    path=tmp_path / f"{cls_idx}_s_{s_idx}.jpg",
                    rel_path=f"{cls_name}/s_{s_idx}.jpg",
                    label=cls_name,
                    sha256=f"sha_{cls_idx}_s_{s_idx}",
                    phash=1000 + gid,
                    group_id=gid,
                )
            )
            gid += 1

    split_a = split_groups_stratified(grouped, seed=42)
    split_b = split_groups_stratified(grouped, seed=42)

    for split_name in ("train", "validation", "test"):
        assert [r.rel_path for r in split_a[split_name]] == [
            r.rel_path for r in split_b[split_name]
        ]

    train_g = {r.group_id for r in split_a["train"]}
    val_g = {r.group_id for r in split_a["validation"]}
    test_g = {r.group_id for r in split_a["test"]}
    assert train_g.isdisjoint(val_g)
    assert train_g.isdisjoint(test_g)
    assert val_g.isdisjoint(test_g)

    for split_name in ("train", "validation", "test"):
        present_classes = {r.label for r in split_a[split_name]}
        assert present_classes == set(classes)


def test_phash_near_duplicate_grouping_keeps_cluster_in_same_split(tmp_path: Path) -> None:
    """Verify perceptually near-duplicate images cluster together and stay in one split."""
    base_img = _make_patterned_image(128, 96, seed_offset=0)
    near_dup_img = base_img.copy()
    near_dup_img.putpixel((0, 0), (35, 125, 45))  # tiny localized pixel tweak

    p1 = compute_phash(base_img)
    p2 = compute_phash(near_dup_img)

    clean = [
        CleanImageRecord(tmp_path / "b1.jpg", "Leaf Blast/b1.jpg", "Leaf Blast", "s1", p1),
        CleanImageRecord(tmp_path / "b2.jpg", "Leaf Blast/b2.jpg", "Leaf Blast", "s2", p2),
    ]
    for idx in range(18):
        distinct = _make_patterned_image(128, 96, seed_offset=idx + 3)
        # Rotate/flip variations to generate distinct pHashes
        if idx % 2 == 1:
            distinct = distinct.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        if idx % 3 == 0:
            distinct = distinct.transpose(Image.Transpose.ROTATE_180)
        clean.append(
            CleanImageRecord(
                tmp_path / f"d_{idx}.jpg",
                f"Leaf Blast/d_{idx}.jpg",
                "Leaf Blast",
                f"sd_{idx}",
                compute_phash(distinct) ^ (idx * 0x1010101010101),
            )
        )

    clustered = cluster_near_duplicates(clean, phash_threshold=4)
    gids = {r.rel_path: r.group_id for r in clustered.grouped_records}
    assert gids["Leaf Blast/b1.jpg"] == gids["Leaf Blast/b2.jpg"]

    splits = split_groups_stratified(clustered.grouped_records, seed=42)
    b1_split = next(s for s, items in splits.items() if any(r.rel_path == "Leaf Blast/b1.jpg" for r in items))
    b2_split = next(s for s, items in splits.items() if any(r.rel_path == "Leaf Blast/b2.jpg" for r in items))
    assert b1_split == b2_split


def test_end_to_end_pipeline_outputs_and_preserves_raw(tmp_path: Path) -> None:
    """Verify full preprocessing creates split dirs/CSVs and leaves raw files untouched."""
    raw_dir = tmp_path / "raw"
    out_dir = tmp_path / "processed"
    classes = ["Leaf Blast", "Brown Spot", "Healthy Rice Leaf"]

    raw_bytes_before: dict[Path, bytes] = {}
    for cls_idx, cls_name in enumerate(classes):
        cls_dir = raw_dir / cls_name
        cls_dir.mkdir(parents=True)
        for i in range(10):
            img = Image.new("RGB", (120 + i * 5, 90), ((cls_idx * 70 + i * 17) % 255, 130, 50))
            draw = ImageDraw.Draw(img)
            draw.rectangle([10 + i * 3, 10, 40 + i * 3, 50], fill=(240, 200, (cls_idx * 90) % 255))
            p = cls_dir / f"img_{i}.jpg"
            img.save(p, format="JPEG", quality=95)
            raw_bytes_before[p] = p.read_bytes()

    # Add 1 within-class duplicate and 1 cross-class duplicate pair
    dup_within = raw_dir / "Leaf Blast" / "img_0_dup.jpg"
    dup_within.write_bytes(raw_bytes_before[raw_dir / "Leaf Blast" / "img_0.jpg"])
    raw_bytes_before[dup_within] = dup_within.read_bytes()

    conflict_bytes = Image.new("RGB", (100, 100), (12, 34, 56))
    c1 = raw_dir / "Leaf Blast" / "conflict.jpg"
    c2 = raw_dir / "Brown Spot" / "conflict.jpg"
    conflict_bytes.save(c1, format="JPEG")
    c2.write_bytes(c1.read_bytes())
    raw_bytes_before[c1] = c1.read_bytes()
    raw_bytes_before[c2] = c2.read_bytes()

    summary = run_rice_preprocessing(
        raw_dir=raw_dir,
        output_dir=out_dir,
        project_root=tmp_path,
        phash_threshold=4,
        seed=42,
    )

    assert summary["original_image_count"] == 33
    assert summary["exact_within_class_exclusions_count"] == 1
    assert summary["cross_class_conflict_exclusions_count"] == 2
    assert summary["retained_image_count"] == 30

    # Raw files must remain completely untouched.
    for path, expected_bytes in raw_bytes_before.items():
        assert path.exists()
        assert path.read_bytes() == expected_bytes

    for split_name in ("train", "validation", "test"):
        assert (out_dir / split_name).is_dir()
        csv_file = out_dir / f"{split_name}.csv"
        assert csv_file.is_file()
        with csv_file.open("r", encoding="utf-8") as f:
            reader = csv.DictReader(f)
            assert reader.fieldnames == ["image_path", "label", "split"]
            rows = list(reader)
            assert len(rows) == summary["split_totals"][split_name]
            for row in rows:
                assert row["split"] == split_name
                img_file = tmp_path / row["image_path"]
                assert img_file.is_file()
                with Image.open(img_file) as out_img:
                    assert out_img.size == (160, 160)
                    assert out_img.mode == "RGB"
                    assert out_img.format == "JPEG"
