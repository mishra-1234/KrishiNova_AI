# RiceyLeafDisease — Original Dataset Download & Audit Report

**Project:** `E:\KrishiNova AI\python-ai-service`  
**Audit Date:** 2026-12-11  
**Policy Compliance:** Original archive downloaded untouched; `Augmented Images.zip` was **not** downloaded; zero original images were deleted, modified, or relabeled; no PyTorch/TensorFlow packages were installed; existing Crop Recommendation, Spring Boot, and React codebases were not modified.

---

## 1. Source Verification & Archive Integrity

| Field | Verified Value |
| :--- | :--- |
| **Dataset Title** | *RiceyLeafDisease: An Extensive Image Dataset of Diverse Rice Leaf Diseases from Different Regions of Bangladesh* |
| **Mendeley Record URL** | `https://data.mendeley.com/datasets/t46kkgh2yw/1` |
| **Verified DOI** | `10.17632/t46kkgh2yw.1` |
| **Verified License** | **CC BY 4.0** (*Creative Commons Attribution 4.0 International* — `http://creativecommons.org/licenses/by/4.0`) |
| **Archive Downloaded** | `Original Images.zip` only (stored at `data/raw/rice_disease/Original_Images.zip`) |
| **Archive Size** | `1,664,385,692` bytes (`1,587.28 MiB` / `1.55 GiB`) |
| **Archive SHA-256** | `eb1e804ae414250d7a333a1c3820c49a520c2f09e2e6a38f280e90f58a4f62fb` (exact match with Mendeley Data API metadata) |
| **Extraction Directory** | `data/raw/rice_disease/original/` (`Original Images/<class_name>/`) |
| **Extracted Size & Files** | `1,679,223,148` bytes (`1,601.43 MiB` / `1.56 GiB`) across `1,701` files |

---

## 2. Class Distribution & Imbalance Analysis

All 8 original class folder names were preserved verbatim inside `data/raw/rice_disease/original/Original Images/`:

| Class Folder Name | Raw Image Count | Share of Total | Within-Class SHA-256 Redundant Copies | Cross-Class Conflict Copies | Clean Unique Non-Conflicting Count |
| :--- | ---: | ---: | ---: | ---: | ---: |
| `Leaf Blast` | 305 | 17.93% | 34 | 1 | 270 |
| `Sheath Blight` | 271 | 15.93% | 4 | 0 | 267 |
| `Brown Spot` | 267 | 15.70% | 7 | 0 | 260 |
| `Rice Hispa` | 215 | 12.64% | 0 | 0 | 215 |
| `Leaf scald` | 189 | 11.11% | 0 | 0 | 189 |
| `Bacterial Leaf Blight` | 180 | 10.58% | 0 | 1 | 179 |
| `Healthy Rice Leaf` | 157 | 9.23% | 3 | 0 | 154 |
| `Narrow Brown Leaf Spot` | 117 | 6.88% | 0 | 0 | 117 |
| **Total** | **1,701** | **100.00%** | **48** | **2 files (1 pair)** | **1,651** *(1,652 unique hashes minus 1 conflicted hash)* |

### Class Imbalance Findings
- **Across all 8 classes (raw):** Max = `305` (`Leaf Blast`), Min = `117` (`Narrow Brown Leaf Spot`), **imbalance ratio = `2.61×`** (`2.31×` after removing duplicates and the conflicting pair).
  - `Narrow Brown Leaf Spot` (`117` images, `6.88%`) and `Healthy Rice Leaf` (`157` images, `9.23%`) are the smallest classes and will require **class-weighted loss** and **training-split-only augmentation** (never pre-split augmentation) if trained across all 8 classes.
- **Across the 4 core target classes** (`Leaf Blast`, `Brown Spot`, `Bacterial Leaf Blight`, `Healthy Rice Leaf`):
  - Raw counts: `305`, `267`, `180`, `157` (**`1.94×` ratio**, `909` total images).
  - Clean deduplicated counts: `270`, `260`, `179`, `154` (**`1.75×` ratio**, `863` total images).

---

## 3. Image Format, Quality, Dimensions & EXIF Findings

| Metric | Audit Result |
| :--- | :--- |
| **Valid Readable Images** | **1,701 / 1,701** (`100%`) — verified with `PIL.Image.verify()` and full pixel decoding via `load()` |
| **Corrupt / Unreadable Files** | **0** |
| **File Extensions** | `.jpg`: `1,701` (`100%`) |
| **Detected PIL Formats** | `JPEG`: `1,701` (`100%`) |
| **Color Modes** | `RGB`: `1,701` (`100%`) — no grayscale, CMYK, or RGBA alpha anomalies |
| **Unique Raw Resolutions** | `74` distinct `(width × height)` combinations |
| **Width Range / Median** | Min `390` px, Max `4,000` px, Median `1,600` px |
| **Height Range / Median** | Min `441` px, Max `3,840` px, Median `1,200` px |

### Top Native Resolutions (Before EXIF Transpose)
- `1600 × 1200`: **1,572 images** (`92.42%`)
- `4000 × 3000`: **29 images** (`1.70%`)
- `2160 × 3840`: **14 images** (`0.82%`)
- `3840 × 2160`: **8 images** (`0.47%`)
- `2448 × 3264`: **3 images** (`0.18%`)
- Remaining `75` images (`4.41%`): `69` distinct cropped/mobile aspect ratios (e.g., `1200×1470`, `1200×1416`, `1600×720`, down to `390` px minimum width).

### Critical Preprocessing Finding — EXIF Orientation Tags
- **EXIF Orientation `6` (90° CW rotation needed for upright display):** `1,510` images (`88.77%`)
- **EXIF Orientation `1` (Normal):** `156` images (`9.17%`)
- **EXIF Orientation `3` (180° rotation):** `33` images (`1.94%`)
- **EXIF Orientation `8` (270° rotation):** `2` images (`0.12%`)

Because **88.8% of images rely on EXIF Orientation `6`**, the future preprocessing pipeline **must call `PIL.ImageOps.exif_transpose()`** before resizing so training images match upright smartphone/web uploads during FastAPI inference.

---

## 4. Exact SHA-256 Duplicate Audit

Out of `1,701` files, there are **`1,652` unique SHA-256 hashes** and **`49` exact duplicate pairs (`49` redundant files, all 2 copies each)**:

1. **Cross-Class Exact Duplicate (Label Conflict — 1 pair / 2 files):**
   - SHA-256: `f788382af1a79265bb3f3aa0d0c11587e56610649e02f05b9ebc84314394839e` (`965,642` bytes, `1600×1200`)
   - File A: `Original Images\Bacterial Leaf Blight\Bacterial_leaf_Blight  (33).jpg`
   - File B: `Original Images\Leaf Blast\Leaf_blast  (289).jpg`
   - *Action for future preprocessing stage:* Exclude **both** conflicting copies from any processed split (do not alter `data/raw/rice_disease/original/`).

2. **Within-Class Exact Duplicates (48 pairs / 48 redundant copies):**
   - `Leaf Blast`: **34** redundant copies (noticeable inflation from `305` raw down to `271` before conflict exclusion, `270` clean)
   - `Brown Spot`: **7** redundant copies (`267` → `260`)
   - `Sheath Blight`: **4** redundant copies (`271` → `267`)
   - `Healthy Rice Leaf`: **3** redundant copies (`157` → `154`)
   - `Bacterial Leaf Blight`, `Leaf scald`, `Narrow Brown Leaf Spot`, `Rice Hispa`: **0** within-class exact duplicates.
   - *Action for future preprocessing stage:* Keep only 1 canonical copy per SHA-256 hash inside `data/processed/` prior to splitting so identical files can never leak across train, validation, and test splits. Additionally, run perceptual-hash (`pHash` / `dHash`) clustering on the processed dataset to group near-duplicate burst shots before splitting.

---

## 5. Readiness Verdict for Next Stage

The dataset archive and extracted originals are **clean, intact (0 corrupt files), properly licensed (CC BY 4.0), and verified**. Before model training begins in the next phase, an offline preprocessing step writing to `data/processed/rice_disease/` should:
1. Apply `ImageOps.exif_transpose()` and convert to `RGB`.
2. Exclude the `1` cross-class duplicate pair and deduplicate the `48` exact within-class duplicates (plus check perceptual near-duplicates).
3. Perform a **stratified train/val/test split** before any training-only data augmentation, and pre-resize processed images (e.g., `256×256`) for fast 8 GB RAM CPU training.
