# Rice Leaf Disease Detection — Dataset & Model Feasibility Research

**Project:** `E:\KrishiNova AI\python-ai-service`  
**Phase:** Research & Architecture Feasibility (No model training or large ML library installation performed)  
**Target Environment:** Windows, Python 3.11, 8 GB RAM laptop (CPU-only execution)

---

## 1. Executive Summary

- **Primary Recommended Dataset:** **RiceyLeafDisease** (`DOI: 10.17632/t46kkgh2yw.1` on Mendeley Data) — licensed under **CC BY 4.0**, includes **all four target classes** (`Healthy Rice Leaf`, `Leaf Blast`, `Bacterial Leaf Blight`, `Brown Spot`) plus four additional classes, and cleanly separates **1,701 original images** (`Original Images.zip`) from **5,188 augmented images** (`Augmented Images.zip`).
  - *Required pre-training verification step:* The `1.66 GB` `Original Images.zip` archive must be downloaded and audited locally before training to verify exact per-class original counts, native image dimensions, and perceptual-hash duplicates, because Mendeley's metadata API does not itemize per-class original counts outside the archive.
- **Strongest Expert-Verified Alternative (if 4-class scope without Leaf Blast is acceptable, or as an external validation source):** **RiceLeafBD** (`DOI: 10.17632/kx9rx8p2mz.1`, **CC BY 4.0**, 1,555 RGB field images across `Healthy`, `Bacterial Leaf Blight`, `Brown Spot`, `Tungro Virus`) — validated by agricultural experts from Jamalpur Krishi Gobeshona Institution.
- **Recommended Model & Runtime Approach:** **MobileNetV2** (ImageNet-1K pretrained) trained offline with **PyTorch CPU-only** (`torch` + `torchvision`, two-stage transfer learning on pre-resized `256×256` originals with strict pre-split deduplication), with optional export to **ONNX Runtime** (`onnxruntime`) for minimal FastAPI inference memory footprint.

---

## 2. Public Rice Leaf Disease Dataset Audit

All licenses below were verified directly against Mendeley Data's `data_licence` metadata API, DataCite's SPDX DOI registry (`rightsList`), and the UCI ML Repository API rather than assuming Kaggle or GitHub mirror labels are accurate.

| Dataset | Source & DOI / ID | Verified License | Total Images | Target Class Coverage (Healthy, Blast, Blight, Brown Spot) | Label Reliability & Quality Verdict |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **RiceyLeafDisease** *(Hasan et al., 2023)* | [Mendeley Data](https://data.mendeley.com/datasets/t46kkgh2yw/1)<br>`10.17632/t46kkgh2yw.1` | **CC BY 4.0** (SPDX `cc-by-4.0`) | 1,701 original + 5,188 augmented (separate ZIPs) | **All 4 covered** (+ Leaf Scald, Narrow Brown Leaf Spot, Rice Hispa, Sheath Blight) | **Recommended.** Clean split between originals and augmentations; requires local archive audit for exact per-class original counts & near-duplicates. |
| **RiceLeafBD** *(Rimi & Chowdhury, 2025)* | [Mendeley Data](https://data.mendeley.com/datasets/kx9rx8p2mz/1)<br>`10.17632/kx9rx8p2mz.1` | **CC BY 4.0** (SPDX `cc-by-4.0`) | 1,555 original RGB images | **3 of 4** (`Healthy`, `Bacterial Leaf Blight`, `Brown Spot` + `Tungro Virus`; **no Leaf Blast**) | **High reliability.** Expert-validated at Jamalpur Krishi Gobeshona Institution; 2.1× class imbalance and very large native photos (`12000×6750`). |
| **RiceLeafDisease-BD5** *(Islam et al., 2026)* | [Mendeley Data](https://data.mendeley.com/datasets/sjkptpgv79/2)<br>`10.17632/sjkptpgv79.2` | **CC BY 4.0** (SPDX `cc-by-4.0`) | 2,545 field images (`21.6 MB` `.rar`) | **2 of 4** (`Normal Leaf`, `Blast` + `Sheath Blight`, `Tungro`, `Narrow Brown Spot`; **no Blight, no Brown Spot**) | **High reliability.** Expert & extension-officer verified; co-infected/ambiguous samples removed; 2.8× class imbalance. |
| **Rice Leaf Disease Image Samples** *(Sethy et al., 2020/2024)* | [Mendeley Data](https://data.mendeley.com/datasets/fwcj7stb8r/2)<br>`10.17632/fwcj7stb8r.2` | **CC BY 4.0** (SPDX `cc-by-4.0`) | 5,932 field images (`179.4 MB` `.7z`) | **3 of 4** (`Bacterial blight`, `Blast`, `Brown Spot` + `Tungro`; **no Healthy class**) | **Incomplete for end-user app.** Missing healthy leaves; literature notes multi-angle near-duplicates requiring perceptual hashing. |
| **Dhan-Shomadhan** *(Bangladesh Local Rice)* | [Mendeley Data](https://data.mendeley.com/datasets/4f34... / Dhan-Shomadhan) | **CC BY 4.0** | 1,106 images (field + white bg) | **2 of 4** (`Rice Blast`, `Brown Spot` + `Leaf Scald`, `Tungro`, `Sheath Blight`; **no Healthy, no Blight**) | **Partial class coverage**; paired field + white-background shots of the same leaves require grouped splitting to avoid leakage. |
| **Multi-Class Rice Leaf Disease** *(Hasan et al., 2026)* | [Mendeley Data](https://data.mendeley.com/datasets/n8jpkpfz5p/1)<br>`10.17632/n8jpkpfz5p.1` | **CC BY 4.0** (SPDX `cc-by-4.0`) | Claims 6,758; API lists **6,712** top-level files | Claims 10 classes including all 4 targets | **Not recommended.** File count mismatch (6,712 vs 6,758), flat unfoldered upload, and mixed filename conventions (`(37).JPG` vs `1016.jpg`) indicate merged third-party scrapes with high duplicate/leakage risk. |
| **UCI Rice Leaf Diseases** *(Prajapati et al., 2017)* | [UCI ML Repository #486](https://archive.ics.uci.edu/dataset/486/rice+leaf+diseases) | **CC BY 4.0** (on UCI web page; API field `None`) | 120 `.jpg` images | **2 of 4** (`Bacterial leaf blight`: 40, `Brown spot`: 40, `Leaf smut`: 40; **no Healthy, no Blast**) | **Too small & lab-only.** White-background captures only; insufficient for deep transfer learning or real field photos. |

---

## 3. Detailed Verification of Top Candidate Datasets

### 3.1 Primary Choice: RiceyLeafDisease (`10.17632/t46kkgh2yw.1`)
- **Authors:** Mehedi Hasan, Sonia Khatun, Md. Abu Raihan, Abdul Hasib Uddin (Khwaja Yunus Ali University, Bangladesh).
- **Source URL:** `https://data.mendeley.com/datasets/t46kkgh2yw/1`
- **Direct Archive URLs (verified via Mendeley API):**
  - `Original Images.zip` (`1,664,385,692` bytes / ~1.55 GiB): `https://data.mendeley.com/public-files/datasets/t46kkgh2yw/files/ad910789-b1f6-47d3-8115-70b5865605f8/file_downloaded`
  - `Augmented Images.zip` (`2,016,076,446` bytes / ~1.88 GiB): `https://data.mendeley.com/public-files/datasets/t46kkgh2yw/files/fc3079f0-ee31-4d43-8bbe-b67fe87332aa/file_downloaded`
- **License & Usage Restrictions:** **CC BY 4.0** (`http://creativecommons.org/licenses/by/4.0`). Allows commercial and non-commercial use, modification, and redistribution provided appropriate credit is given, a link to the license is included, and changes are indicated without implying endorsement.
- **Classes (8 total):**
  1. `Bacterial Leaf Blight` (*Xanthomonas oryzae pv. oryzae*) — **Target class**
  2. `Brown Spot` (*Cochliobolus miyabeanus*) — **Target class**
  3. `Leaf Blast` (*Pyricularia oryzae*) — **Target class**
  4. `Healthy Rice Leaf` — **Target class**
  5. `Leaf Scald` (*Microdochium oryzae*)
  6. `Narrow Brown Leaf Spot` (*Cercospora janseana*)
  7. `Rice Hispa` (*Dicladispa armigera*)
  8. `Sheath Blight` (*Rhizoctonia solani*)
- **Format & Dimensions:** Smartphone RGB `.jpg` / `.jpeg` images collected July–October 2023 across Sirajganj and Pabna Zilla under outdoor and indoor lighting with varying native resolutions.
- **Known Limitations & Data Hygiene Requirements:**
  1. We must download **only `Original Images.zip`** (never `Augmented Images.zip`) so augmented variants cannot leak across train/validation/test splits.
  2. Exact per-class counts of the 1,701 original images (reported in secondary summaries as roughly ~163–310 per class) and exact pixel dimensions could not be inspected remotely because Mendeley returned HTTP `403` on unauthenticated `HEAD` range probes. These must be verified locally right after download.
  3. Mendeley metadata does not explicitly state independent agronomist sign-off; cross-checking sample accuracy and running SHA-256 + perceptual-hash (`pHash`) deduplication prior to splitting is mandatory.

### 3.2 Expert-Validated Backup: RiceLeafBD (`10.17632/kx9rx8p2mz.1`)
- **Authors:** Sadia Afrin Rimi, Md Jalal Uddin Chowdhury (`arXiv:2501.08912`).
- **Source URL:** `https://data.mendeley.com/datasets/kx9rx8p2mz/1` (`Original Images.zip`, `497,906,237` bytes / ~475 MiB).
- **License:** **CC BY 4.0**.
- **Exact Per-Class Distribution (1,555 RGB `.jpg`/`.png` images):**
  - `Tungro Virus`: **530** (34.1%)
  - `Bacterial Leaf Blight`: **417** (26.8%)
  - `Brown Spot`: **356** (22.9%)
  - `Healthy`: **252** (16.2%)
- **Dimensions:** Mixed high-resolution smartphone photos (`12,000 × 6,750` on Samsung Galaxy S21 Ultra and `3,000 × 4,000` on Redmi Note 9).
- **Label Reliability:** High — validated with agricultural experts from Jamalpur Krishi Gobeshona Institution, includes CSV metadata.
- **Limitation:** Does **not** contain `Rice Leaf Blast`, and exhibits a 2.1× class imbalance (`530` vs `252`). Useful either as a 4-class alternate scope or as an external cross-dataset validation test for shared classes (`Healthy`, `Bacterial Leaf Blight`, `Brown Spot`).

---

## 4. Model & Runtime Feasibility for Windows, Python 3.11, and 8 GB RAM

### 4.1 Framework Comparison (CPU-Only Windows x86_64)

| Framework Stack | Approx. Download / Disk Size | Baseline Import RAM | Suitability for 8 GB Laptop |
| :--- | :--- | :--- | :--- |
| **PyTorch CPU-only (`torch` + `torchvision` from PyTorch CPU index)** *(Recommended for training)* | ~170–210 MB download; ~450–650 MB installed | ~180–280 MB | **Best training fit.** Much smaller than CUDA PyTorch (>2.5 GB) and TensorFlow; clean Python 3.11 Windows support. |
| **ONNX Runtime (`onnxruntime`)** *(Optional inference-only runtime)* | ~15–20 MB download; ~40–50 MB installed | ~40–80 MB | **Best production inference fit.** Exporting the trained PyTorch model to `.onnx` keeps FastAPI memory minimal alongside the existing scikit-learn crop model. |
| **TensorFlow (`tensorflow`)** | ~400–500 MB download; ~1.2–1.5 GB installed | ~350–500 MB | **Heavier than needed.** Large disk/RAM footprint; native Windows GPU support was dropped in TF 2.11+ anyway. |

### 4.2 Lightweight Pretrained Backbone Comparison (`224 × 224` RGB Input)

| Architecture | Parameters | Approx. MACs / FLOPs | Exported Model Size (FP32) | Single-Image CPU Inference Latency | Est. CPU Training Peak RAM (`batch_size=16`) | Est. Training Time (15–20 epochs, ~1,400–1,700 pre-resized images) | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **MobileNetV2 (1.0x)** *(Recommended)* | ~3.5M | ~300–315M | ~9–14 MB | ~25–50 ms | ~1.5–2.0 GB | ~15–30 min | **Best balance.** Mature inverted-residual backbone, strong lesion texture accuracy, rock-solid ONNX export, widely validated on rice leaf datasets. |
| **MobileNetV3-Small** | ~2.5M | ~60–66M | ~6–10 MB | ~15–30 ms | ~1.0–1.5 GB | ~8–15 min | Fastest on CPU and lowest RAM, though slightly weaker fine-grained accuracy between visually similar spots. |
| **ShuffleNetV2 (1.0x)** | ~2.3M | ~140–150M | ~5–9 MB | ~15–30 ms | ~1.1–1.6 GB | ~10–18 min | Very CPU cache-friendly; less standardized in plant-pathology transfer learning benchmarks. |
| **EfficientNet-B0** | ~5.3M | ~390M | ~16–21 MB | ~45–85 ms | ~2.0–2.8 GB | ~25–45 min | Strong accuracy potential, but ~1.5–2× slower on CPU and higher memory usage on 8 GB RAM. |

### 4.3 Critical 8 GB RAM Safeguards on Windows
1. **Offline Pre-Resizing:** High-res smartphone images (`3000×4000` to `12000×6750`) must be decoded and resized **once** during preprocessing (e.g., `256×256` RGB JPEG) before training starts. Decoding multi-megapixel images inside training epochs causes severe RAM spikes and CPU bottlenecks.
2. **Windows DataLoader Configuration:** Use `num_workers=0` and `batch_size=16` (or `8` if RAM is shared with IDE/browser) to prevent Windows process-spawning from duplicating Python/PyTorch memory across workers.
3. **Class Imbalance & Anti-Leakage Controls:**
   - Compute SHA-256 and perceptual hashes (`pHash`) across `Original Images.zip` and cluster/deduplicate near-identical shots **before** stratified `70% / 15% / 15%` (train/val/test) splitting.
   - Apply flips/rotations/color jitter **strictly on the training transform pipeline** and use class-weighted Cross-Entropy loss if per-class counts are imbalanced.
   - Use **two-stage transfer learning**: Stage 1 trains only the classifier head (frozen backbone, ~5–8 epochs); Stage 2 fine-tunes the final inverted-residual blocks with `AdamW` (`lr=1e-4`) and early stopping on validation macro-F1.

---

## 5. Recommended Implementation Plan (Next Phase)

Do **not** begin training until Step 1's local dataset audit passes cleanly.

1. **Step 1 — Dataset Acquisition & Local Quality Audit**
   - Download **only** `Original Images.zip` from `RiceyLeafDisease` (`10.17632/t46kkgh2yw.1`) into an untracked local directory `data/raw/rice_leaf_disease/` (gitignored).
   - Write an offline audit script (`training/audit_rice_dataset.py`) to verify:
     - Exact image counts per class (and decide whether to train on the 4 core classes `[Healthy Rice Leaf, Leaf Blast, Bacterial Leaf Blight, Brown Spot]` or all 8 classes based on sample counts and class balance).
     - Corrupt/unreadable image checks, color channels (RGB conversion), and native dimension distributions.
     - Exact (SHA-256) and near-duplicate (perceptual hash) detection and removal prior to splitting.
   - Save a clean stratified manifest (`train` / `val` / `test` splits) and pre-resized `256×256` copies to `data/processed/rice_leaf_disease/`.

2. **Step 2 — Lightweight Dependency Setup**
   - Install **CPU-only** `torch` and `torchvision` (from `https://download.pytorch.org/whl/cpu`) plus `onnxruntime` (if exporting to ONNX for inference) and `imagehash` in `.venv`.
   - Confirm no CUDA bloat, TensorFlow, or unrelated heavy packages are pulled in, and update `requirements.txt`.

3. **Step 3 — Offline Training & Evaluation (`training/train_rice_disease.py`)**
   - Train `MobileNetV2` (two-stage transfer learning with `random_state=42`, class weights, and training-only augmentations).
   - Evaluate strictly on the untouched `test` split: accuracy, macro/weighted precision, recall, F1-score, per-class metrics, and confusion matrix.
   - Benchmark a second lightweight backbone (`MobileNetV3-Small`) only if latency/size requires comparison.
   - Save the trained weights (`.onnx` or `.pt` + class labels + preprocessing parameters + evaluation metadata JSON) under `artifacts/rice_disease/`.

4. **Step 4 — FastAPI Inference Integration (Separate from Crop Recommendation)**
   - Add `app/models/rice_disease_model.py`, `app/schemas/rice_disease.py`, `app/services/rice_disease_service.py`, and `app/api/v1/rice_disease.py` (registered in `app/api/v1/router.py`).
   - Expose:
     - `POST /api/v1/rice-disease/predict` (`UploadFile` with strict MIME/magic-byte validation for JPEG/PNG/WebP, max file size guard e.g. 5 MB, predicted class, confidence, top-3 probabilities, low-confidence warning flag, model version).
     - `GET /api/v1/rice-disease/model-info` (status, dataset citation/license, test metrics, supported classes).
   - Update `app/services/system_service.py` so `plant-disease-detection` reflects live artifact status without altering existing crop recommendation or system endpoints.

5. **Step 5 — Automated Testing (`tests/test_rice_disease.py`)**
   - Test valid RGB leaf image uploads, invalid file types/corrupted bytes/oversized uploads (`400`/`415`/`422`), unavailable model (`503`), and `model-info` responses using `pytest`.
