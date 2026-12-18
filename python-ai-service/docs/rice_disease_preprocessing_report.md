# RiceyLeafDisease — Dataset Preprocessing & Splitting Report

**Project:** `E:\KrishiNova AI\python-ai-service`  
**Pipeline Module:** `training/rice_preprocessing.py`  
**Summary Artifact:** `data/processed/rice_disease/preprocessing_summary.json`  
**Hardware Profile:** AMD Ryzen 5 5500U, 8 GB RAM, Windows 11, CPU-only (`num_workers=0`, single-image streaming, no CUDA, no PyTorch/TensorFlow installed)

---

## 1. High-Level Summary

| Metric | Value |
| :--- | ---: |
| **Original Images (Untouched Raw)** | **1,701** |
| **Exact Within-Class Duplicate Exclusions** | **48** |
| **Cross-Class Conflict Exclusions** | **2** *(1 ambiguous SHA-256 pair)* |
| **Retained Processed Images** | **1,651** |
| **Near-Duplicate Multi-Image Groups (`pHash <= 4`)** | **102** groups *(295 images; all retained, kept within same split)* |
| **Total Independent Group Units** | **1,458** *(102 multi-image groups + 1,356 singletons)* |
| **Train / Validation / Test Split** | **1,156** (`70.02%`) / **249** (`15.08%`) / **246** (`14.90%`) |
| **Random Seed** | `42` |
| **Processed Image Dimensions & Format** | `160 × 160`, `RGB`, `JPEG` (`quality=92`, aspect-ratio preserved via black padding after `ImageOps.exif_transpose()`) |
| **Processed Dataset Disk Footprint** | `15.48 MiB` (vs. `1,601.43 MiB` raw extracted) |
| **Measured Peak Process Memory (RSS)** | **197.0 MiB** (`PeakWorkingSetSize`, safety cap `2048.0 MiB`) |

All `1,701` original files under `data/raw/rice_disease/original/` remain **unmodified and intact**.

---

## 2. Exact Duplicate & Cross-Class Conflict Exclusions

### 2.1 Cross-Class Conflict Exclusions (2 Files Excluded)
One exact SHA-256 hash (`f788382af1a79265bb3f3aa0d0c11587e56610649e02f05b9ebc84314394839e`) appeared in two different class folders. Because the true label cannot be determined without re-inspection by an agronomist, **both copies were excluded** from `data/processed/rice_disease/`:

1. `Bacterial Leaf Blight/Bacterial_leaf_Blight  (33).jpg`
2. `Leaf Blast/Leaf_blast  (289).jpg`

### 2.2 Within-Class Exact SHA-256 Exclusions (48 Files Excluded)
For each within-class exact SHA-256 duplicate group, **1 canonical copy** (first in sorted relative-path order) was retained and redundant copies were excluded. All 48 excluded file paths and SHA-256 hashes are recorded in `data/processed/rice_disease/preprocessing_summary.json`:

| Class | Raw Count | Within-Class Exclusions | Cross-Class Exclusions | Retained Count |
| :--- | ---: | ---: | ---: | ---: |
| `Leaf Blast` | 305 | 34 | 1 | **270** |
| `Sheath Blight` | 271 | 4 | 0 | **267** |
| `Brown Spot` | 267 | 7 | 0 | **260** |
| `Rice Hispa` | 215 | 0 | 0 | **215** |
| `Leaf scald` | 189 | 0 | 0 | **189** |
| `Bacterial Leaf Blight` | 180 | 0 | 1 | **179** |
| `Healthy Rice Leaf` | 157 | 3 | 0 | **154** |
| `Narrow Brown Leaf Spot` | 117 | 0 | 0 | **117** |
| **Total** | **1,701** | **48** | **2** | **1,651** |

---

## 3. Near-Duplicate Grouping (`pHash`)

- **Method:** 63-bit 2D DCT perceptual hash computed on EXIF-transposed grayscale `32×32` images (`scipy.fft.dctn`), excluding the `[0, 0]` DC coefficient, clustered via Union-Find at Hamming distance `<= 4`.
- **Policy:** Near-duplicates were **not deleted**; every image in a near-duplicate cluster received the same `group_id` so all cluster members were assigned to the **same split** (`train`, `validation`, or `test`), eliminating burst-shot leakage across evaluation boundaries.
- **Cross-Class Near-Duplicates at Threshold `<= 4`:** **0** (clean separation across classes).
- **Group Size Distribution (102 multi-image groups covering 295 images):**
  - Size `2`: `59` groups
  - Size `3`: `20` groups
  - Size `4`: `11` groups
  - Size `5`: `6` groups
  - Size `6`: `3` groups
  - Size `7`: `1` group
  - Size `8`: `1` group
  - Size `10`: `1` group

| Class | Multi-Image Near-Dup Groups | Images Inside Multi-Image Groups |
| :--- | ---: | ---: |
| `Brown Spot` | 32 | 104 |
| `Leaf Blast` | 25 | 66 |
| `Leaf scald` | 11 | 36 |
| `Rice Hispa` | 11 | 36 |
| `Bacterial Leaf Blight` | 11 | 22 |
| `Sheath Blight` | 7 | 15 |
| `Healthy Rice Leaf` | 4 | 13 |
| `Narrow Brown Leaf Spot` | 1 | 3 |
| **Total** | **102** | **295** |

---

## 4. Stratified Group Split Counts (`seed=42`)

Target split ratios: **70% Train / 15% Validation / 15% Test**. Every class is represented in all three splits, and zero exact or perceptual duplicate groups cross split boundaries.

| Class | Retained | Train (~70%) | Validation (~15%) | Test (~15%) |
| :--- | ---: | ---: | ---: | ---: |
| `Leaf Blast` | 270 | 189 | 41 | 40 |
| `Sheath Blight` | 267 | 187 | 40 | 40 |
| `Brown Spot` | 260 | 182 | 39 | 39 |
| `Rice Hispa` | 215 | 151 | 32 | 32 |
| `Leaf scald` | 189 | 132 | 29 | 28 |
| `Bacterial Leaf Blight` | 179 | 125 | 27 | 27 |
| `Healthy Rice Leaf` | 154 | 108 | 23 | 23 |
| `Narrow Brown Leaf Spot` | 117 | 82 | 18 | 17 |
| **Total** | **1,651** | **1,156** (`70.02%`) | **249** (`15.08%`) | **246** (`14.90%`) |

### Output Directory Layout
- `data/processed/rice_disease/train/<class>/*.jpg` (`1,156` files)
- `data/processed/rice_disease/validation/<class>/*.jpg` (`249` files)
- `data/processed/rice_disease/test/<class>/*.jpg` (`246` files)
- `data/processed/rice_disease/train.csv` (`image_path,label,split`)
- `data/processed/rice_disease/validation.csv` (`image_path,label,split`)
- `data/processed/rice_disease/test.csv` (`image_path,label,split`)
- `data/processed/rice_disease/preprocessing_summary.json`

---

## 5. Image Processing Specification

For each retained image (processed strictly **one image at a time**):
1. `PIL.ImageOps.exif_transpose(img)` — corrects camera rotation tags (critical since `88.77%` of raw images carry EXIF Orientation `6`).
2. `.convert("RGB")` — ensures uniform 3-channel RGB output.
3. `PIL.ImageOps.pad(..., (160, 160), method=Image.Resampling.LANCZOS, color=(0, 0, 0), centering=(0.5, 0.5))` — resizes to `160 × 160` while preserving original aspect ratio via symmetrical black padding.
4. Saved as `.jpg` (`JPEG`, `quality=92`, `optimize=True`).

---

## 6. Class & Split Limitations Observed

1. **Class Imbalance (`2.31×` across 8 classes):** `Narrow Brown Leaf Spot` has `117` total retained images (`82` train / `18` val / `17` test) and `Healthy Rice Leaf` has `154` (`108` / `23` / `23`), compared to `Leaf Blast` (`270`) and `Sheath Blight` (`267`). During future training, **class-weighted cross-entropy loss** and **training-split-only data augmentation** should be used.
2. **Burst Photography Density in `Brown Spot`:** `104` of `260` `Brown Spot` images (`40.0%`) fall into `32` perceptual near-duplicate groups (up to size `10`), meaning independent visual scene diversity is somewhat narrower than the raw count suggests. Grouping by `pHash` prevented these burst clusters from inflating validation/test accuracy.
3. **Small Validation/Test Counts for Minority Classes:** With `17–18` images in `Narrow Brown Leaf Spot` and `23` in `Healthy Rice Leaf` per evaluation split, each single misclassified test image shifts per-class recall by ~4.3–5.9 percentage points; macro-F1 and confusion matrix reporting will be essential during evaluation.
4. **Aspect-Ratio Padding Tradeoff:** Most upright images (`1200×1600`, 3:4 portrait) resize to `120×160` with `20 px` left/right black padding inside `160×160`. Inference preprocessing in the future FastAPI service **must apply the exact same `exif_transpose` + `RGB` + `pad((160, 160))` transform** so production inputs match training inputs.
