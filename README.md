<div align="center">

<img src="frontend/public/krishinova-social-preview.png" alt="KrishiNova AI: smart farming platform banner" width="100%" />

# 🌱 KrishiNova AI

### AI-Powered Smart Agriculture Platform

A full-stack platform that brings farm management, rice leaf disease detection, crop guidance, weather, mandi prices and an AI farming assistant into one workspace, in **English, हिन्दी and ଓଡ଼ିଆ**.

**[🚀 Live Demo](https://krishi-nova-ai.vercel.app/)** &nbsp;•&nbsp;
**[💻 Repository](https://github.com/mishra-1234/KrishiNova_AI)** &nbsp;•&nbsp;
**[📘 AI API Docs](https://krishinova-ai-python.onrender.com/docs)**

![Java](https://img.shields.io/badge/Java-21-C47752)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2-657C52?logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-19-164E4A?logo=react&logoColor=white)
![Python](https://img.shields.io/badge/Python-3.11-164E4A?logo=python&logoColor=white)
![FastAPI](https://img.shields.io/badge/FastAPI-657C52?logo=fastapi&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-373B32?logo=postgresql&logoColor=white)
![PyTorch](https://img.shields.io/badge/PyTorch-C47752?logo=pytorch&logoColor=white)

</div>

---

## 📖 Overview

Farmers make decisions about crops, disease, water and selling prices using information that is scattered across many places. KrishiNova AI gathers these tasks into a single web application.

- **Farmers** register, record farms and soil data, upload rice leaf photos, check weather and mandi prices, and ask farming questions.
- **Administrators** view platform statistics and manage users and farms.
- **Engineering:** a React single-page app talks to a Spring Boot REST API, which connects to PostgreSQL, a Python FastAPI model service and external APIs.

> AI and advisory output is guidance only. Confirm important decisions with a local agricultural specialist.

## ✨ Key Features

| Feature | What it does | Needs |
|---|---|---|
| 🔐 **Authentication** | Registration, login, JWT sessions, `FARMER` and `ADMIN` roles | `JWT_SECRET` |
| 👨‍🌾 **Farmer profile** | View and edit profile, upload or remove a profile photo | — |
| 🌾 **Crop recommendation** | Top 3 crops with suitability scores and reasons, using transparent agronomy rules ([model status](#crop-recommendation)) | — |
| 🍃 **Rice disease detection** | MobileNetV2 classifies a leaf photo into 8 classes, with top 3 scores and an advisory warning | AI service |
| 🌦️ **Weather** | Forecast by location search or browser geolocation (Open-Meteo) | — |
| 🏪 **Mandi prices** | Data.gov.in / AGMARKNET prices with filters and comparison | `MANDI_API_KEY` |
| 🤖 **Farming assistant** | Google Gemini answers farming questions and keeps chat history | `GEMINI_API_KEY` |
| 📧 **Forgot password** | Email OTP verification and password reset | Gmail SMTP |
| 🛡️ **Admin console** | Dashboard, user status, farmers, farms and analytics | `ADMIN` account |

**Farm management tools:** farms, soil records, crop cycles, activity planner, expenses and income, reports, government schemes and notifications. Fertilizer, irrigation and yield tools provide baseline advisory estimates, not trained-model predictions.

## 🧰 Technology Stack

| Layer | Technologies |
|---|---|
| **Frontend** | React 19, JavaScript, Vite, Tailwind CSS 4, React Router, Axios, Framer Motion, i18next |
| **Backend** | Java 21, Spring Boot 4.2, Spring Security, Spring Data JPA, Hibernate, Spring AI, JJWT, Maven Wrapper |
| **AI / ML** | Python 3.11, FastAPI, scikit-learn (RandomForest), PyTorch, torchvision (MobileNetV2) |
| **Database** | PostgreSQL (Neon), Flyway |
| **External services** | Google Gemini, Open-Meteo, Data.gov.in / AGMARKNET, Gmail SMTP, OpenWeather (optional) |
| **Deployment** | Vercel, Render, Neon, GitHub |

## 🏗️ System Architecture

```mermaid
flowchart TB
    U([Farmer / Administrator])
    FE["React + Vite SPA<br/>Vercel"]

    subgraph BE["Spring Boot API · Render"]
        SEC["Spring Security + JWT"]
        SVC["Profiles · Farms · Advisory · Admin<br/>Weather · Mandi · Assistant · Password reset"]
        SEC --> SVC
    end

    subgraph PY["FastAPI AI Service · Render"]
        RICE["MobileNetV2<br/>Rice disease"]
        CROP["RandomForest<br/>Crop recommendation"]
    end

    DB[("PostgreSQL<br/>Neon")]
    EXT["Gemini · Open-Meteo<br/>AGMARKNET · Gmail SMTP"]

    U --> FE
    FE -->|HTTPS / REST| SEC
    SVC -->|JPA| DB
    SVC -->|image upload| RICE
    SVC -.->|not yet connected| CROP
    SVC --> EXT

    classDef teal fill:#164E4A,stroke:#D8C39A,color:#E8DCC4
    classDef terra fill:#C47752,stroke:#373B32,color:#ffffff
    classDef herb fill:#657C52,stroke:#373B32,color:#ffffff
    classDef sand fill:#D8C39A,stroke:#373B32,color:#373B32
    class FE,SEC,SVC teal
    class RICE,CROP terra
    class DB herb
    class U,EXT sand
```

## ⚙️ How It Works

| Workflow | Request and response flow |
|---|---|
| **Authentication** | `POST /api/auth/login` → Spring Boot checks the BCrypt password hash → returns a JWT → the SPA sends it as a `Bearer` token. |
| **Crop recommendation** | `POST /api/recommendations/crop` → backend tries the AI provider, then scores the seeded crop catalog by season, pH, temperature, soil type and irrigation → saves and returns the top 3 with their source. |
| **Rice disease** | `POST /api/disease/rice/predict` → backend validates the image → forwards it to FastAPI `POST /api/v1/rice-disease/predict` → returns class, scores and warning. |
| **Weather** | `GET /api/weather/locations` finds a place → `GET /api/weather?latitude=…&longitude=…` → backend calls Open-Meteo → returns the forecast. |
| **Mandi prices** | `GET /api/mandi-prices` with filters → backend queries the Data.gov.in resource → returns normalised price records. |
| **AI assistant** | `POST /api/assistant/chat` → rate check → Gemini is called with a farming system prompt → the exchange is saved and returned. |

## 📁 Project Structure

```text
KrishiNova_AI/
├── frontend/                     # React + Vite single-page app
│   └── src/
│       ├── pages/                # public, auth, farmer and admin screens
│       ├── components/           # shared UI
│       ├── services/             # Axios API clients
│       ├── routes/               # protected and public-only routes
│       └── i18n/                 # English, Hindi, Odia
├── backend/backend/              # Spring Boot API
│   ├── src/main/java/com/krishinova/backend/
│   │   ├── controller/  service/  repository/
│   │   ├── entity/      dto/      enums/
│   │   └── security/    config/   exception/
│   ├── src/main/resources/db/migration/   # Flyway SQL
│   ├── src/test/                 # backend tests
│   ├── postman/                  # Postman collection
│   └── Dockerfile
└── python-ai-service/            # FastAPI model service
    ├── app/                      # routes, schemas, services, model loaders
    ├── artifacts/                # trained models and evaluation files
    │   ├── crop_recommendation/  #   crop_recommendation_model.joblib
    │   └── rice_disease_finetuning/  # best_finetuned_model.pt
    ├── training/                 # preprocessing and training scripts
    └── tests/
```

## 🚀 Local Setup

### Prerequisites

- Git
- Node.js 20.19+ or 22.12+
- JDK 21
- Python 3.11
- PostgreSQL (local or Neon)

Maven does not need to be installed because the Maven Wrapper is included.

### 1. Clone

```bash
git clone https://github.com/mishra-1234/KrishiNova_AI.git
cd KrishiNova_AI
```

### 2. Database

```sql
CREATE DATABASE krishinova_db;
```

Flyway creates the tables and seeds crops and government schemes when the backend starts.

### 3. AI service (port 8000)

```bash
cd python-ai-service
python3.11 -m venv .venv          # Windows: py -3.11 -m venv .venv
source .venv/bin/activate         # Windows PowerShell: .venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

Both model files are expected in `artifacts/` at the paths shown above. Open <http://localhost:8000/docs> to try the models.

### 4. Backend (port 8080)

In a new terminal, from the repository root:

```bash
cd backend/backend
cp .env.example .env              # Windows: copy .env.example .env
```

Edit `.env` with your own values. At minimum:

```properties
DB_URL=jdbc:postgresql://localhost:5432/krishinova_db
DB_USERNAME=postgres
DB_PASSWORD=your_database_password
JWT_SECRET=your_random_secret_of_at_least_32_characters
AI_SERVICE_ENABLED=true
AI_SERVICE_URL=http://localhost:8000

# Optional features
GEMINI_API_KEY=your_api_key_here
MANDI_API_KEY=your_api_key_here
MAIL_USERNAME=your_gmail_address
MAIL_PASSWORD=your_gmail_app_password
```

```bash
./mvnw spring-boot:run            # Windows: .\mvnw.cmd spring-boot:run
```

### 5. Frontend (port 5173)

In a new terminal, from the repository root:

```bash
cd frontend
cp .env.example .env              # Windows: copy .env.example .env
npm install
npm run dev
```

Open <http://localhost:5173>.

### Creating an administrator

Public registration always creates a `FARMER`. To make a local admin, register an account and then run:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'your_email@example.com';
```

Log in again to receive a token with the new role.

> 🔒 Never commit `.env` files, API keys or passwords.

## 🔧 Environment Variables

<details>
<summary><b>Spring Boot backend</b></summary>

| Variable | Required | Purpose / default |
|---|---|---|
| `DB_URL` | ✅ | JDBC URL, starting with `jdbc:postgresql://` |
| `DB_USERNAME`, `DB_PASSWORD` | ✅ | Database credentials |
| `JWT_SECRET` | ✅ | Token signing secret, 32+ characters |
| `JWT_EXPIRATION_SECONDS` | Optional | Token lifetime (`86400`) |
| `PORT` | Optional | Server port (`8080`) |
| `CORS_ALLOWED_ORIGINS` | Production | Comma-separated frontend origins (`http://localhost:5173`) |
| `AI_SERVICE_ENABLED`, `AI_SERVICE_URL` | Optional | General AI provider switch (`false`) and URL |
| `RICE_DISEASE_AI_ENABLED`, `RICE_DISEASE_AI_URL` | Optional | Rice service switch (`true`); URL falls back to `AI_SERVICE_URL` |
| `RICE_DISEASE_AI_CONNECT_TIMEOUT_MS`, `RICE_DISEASE_AI_READ_TIMEOUT_MS` | Optional | Timeouts (`5000`, `20000`) |
| `GEMINI_API_KEY` | For assistant | Google Gemini key |
| `GEMINI_MODEL`, `GEMINI_API_VERSION` | Optional | Model (`gemini-2.5-flash`) and API version |
| `AI_ASSISTANT_ENABLED` | Optional | Switch for the alternative external assistant provider |
| `MANDI_API_KEY` | For mandi prices | Data.gov.in key |
| `MANDI_RESOURCE_ID`, `MANDI_API_BASE_URL` | Optional | Dataset ID and base URL |
| `MANDI_CONNECT_TIMEOUT_MS`, `MANDI_READ_TIMEOUT_MS` | Optional | Timeouts (`5000`, `15000`) |
| `MANDI_API_URL`, `LEGACY_MANDI_API_KEY` | Optional | Legacy mandi provider |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | For OTP email | Gmail address and App Password |
| `WEATHER_API_KEY`, `WEATHER_API_URL` | Optional | OpenWeather, for the `current`, `forecast` and `alerts` routes |
| `OPEN_METEO_API_URL`, `OPEN_METEO_GEOCODING_URL` | Optional | Override Open-Meteo URLs |
| `APP_UPLOAD_DIR`, `PROFILE_PHOTO_UPLOAD_DIR` | Optional | Upload directories |
| `SWAGGER_ENABLED` | Optional | Security access to the OpenAPI paths (`false`) |
| `JPA_SHOW_SQL`, `JPA_FORMAT_SQL` | Optional | SQL logging (`false`) |

The `dev` profile supplies local-only defaults. Do not use it in production.

</details>

<details>
<summary><b>Python AI service</b> (all optional)</summary>

| Variable | Purpose |
|---|---|
| `CORS_ORIGINS` | Comma-separated allowed origins |
| `CROP_MODEL_PATH`, `RICE_MODEL_PATH` | Override model file locations |
| `APP_NAME`, `APP_VERSION` | Service metadata |
| `ENVIRONMENT`, `DEBUG` | Runtime settings |

</details>

<details>
<summary><b>React frontend</b></summary>

| Variable | Required | Purpose |
|---|---|---|
| `VITE_API_BASE_URL` | Production | Backend URL (`http://localhost:8080`) |
| `VITE_SITE_URL` | Optional | Site origin for social preview metadata |

</details>

## 📡 API Reference

Spring Boot base URL: `https://krishinova-ai-backend.onrender.com`. **JWT** means any signed-in user.

| Method | Endpoint | Purpose | Access |
|---|---|---|---|
| **Authentication** | | | |
| POST | `/api/auth/register` | Register (JSON or multipart) | Public |
| POST | `/api/auth/login` | Log in | Public |
| GET | `/api/auth/profile` | Current user | JWT |
| POST | `/api/auth/forgot-password/send-otp` | Email an OTP | Public |
| POST | `/api/auth/forgot-password/verify-otp` | Verify the OTP | Public |
| POST | `/api/auth/forgot-password/reset-password` | Set a new password | Public + reset token |
| **Farmer profile** | | | |
| GET, PUT | `/api/farmer/profile` | Read or update | FARMER |
| GET, POST, PUT, DELETE | `/api/farmer/profile/photo` | Manage photo | FARMER |
| **Crop recommendation** | | | |
| POST | `/api/recommendations/crop` | Get recommendations | FARMER |
| GET | `/api/recommendations`, `/api/recommendations/{id}` | History | FARMER |
| **Disease detection** | | | |
| POST | `/api/disease/rice/predict` | Classify a rice leaf | FARMER |
| GET | `/api/disease/history`, `/api/disease/{id}` | Records from general detection | FARMER |
| **Weather** | | | |
| GET | `/api/weather` | Forecast by coordinates | JWT |
| GET | `/api/weather/locations` | Location search | JWT |
| GET | `/api/weather/current`, `/forecast`, `/alerts` under `/api/weather` | OpenWeather routes | JWT |
| **Mandi prices** | | | |
| GET | `/api/mandi-prices` | Price records | JWT |
| GET | `/api/mandi-prices/{status,states,districts,markets,commodities,compare}` | Status, filters, comparison | JWT |
| GET | `/api/mandi/prices`, `/api/mandi/prices/{cropName}`, `/api/mandi/markets` | Additional price routes | JWT |
| **AI assistant** | | | |
| POST | `/api/assistant/chat` | Ask a question | FARMER, ADMIN |
| GET | `/api/assistant/history` | Chat history | FARMER, ADMIN |
| **Admin** | | | |
| GET | `/api/admin/dashboard` | Statistics | ADMIN |
| GET | `/api/admin/users`, `/api/admin/users/{id}` | Users | ADMIN |
| PUT | `/api/admin/users/{id}/status` | Activate or deactivate | ADMIN |
| GET | `/api/admin/farms`, `/api/admin/farms/{id}` | Farms | ADMIN |

<details>
<summary><b>Farm management and other routes</b></summary>

| Base path | Operations | Access |
|---|---|---|
| `/api/farms`, `/api/crop-cycles`, `/api/planner/activities` | Create, list, read, update, delete | FARMER |
| `/api/soil` | CRUD, plus `GET /farm/{farmId}` | FARMER |
| `/api/finance` | `/expenses` CRUD, `/income` create and list, `/summary` | FARMER |
| `/api/fertilizer`, `/api/irrigation` | `POST /recommend`, `GET /history` (fertilizer also `GET /{id}`) | FARMER |
| `/api/yield` | `POST /predict`, `GET /history`, `GET /{id}` | FARMER |
| `/api/reports` | `GET /farm-summary`, `/crop-summary`, `/financial-summary`, `/yield-summary` | FARMER |
| `/api/crops`, `/api/schemes` | List and read; schemes also `GET /search` | JWT |
| `/api/notifications` | List, `/unread`, `PATCH /{id}/read`, `PATCH /read-all`, `DELETE /{id}` | JWT |
| `/actuator/health` | Health check | Public |

`POST /api/disease/detect` (general plant disease) exists, but the bundled AI service has no matching route, so it needs a separate provider.

</details>

### Python AI service (no authentication)

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/`, `/health` | Status and health |
| GET | `/api/v1/info` | Service information |
| POST | `/api/v1/crop-recommendation/predict` | Crop model inference |
| GET | `/api/v1/crop-recommendation/model-info` | Crop model metadata |
| POST | `/api/v1/rice-disease/predict` | Rice leaf classification (`file` field) |
| GET | `/api/v1/rice-disease/model-info` | Rice model metadata |

Interactive documentation: [Swagger UI](https://krishinova-ai-python.onrender.com/docs)

## 🧠 Machine Learning Models

### Crop Recommendation

- **Model:** scikit-learn `RandomForestClassifier` covering 22 crops, stored as a Joblib bundle.
- **Inputs:** `nitrogen`, `phosphorus`, `potassium`, `temperature`, `humidity`, `ph`, `rainfall`.
- **Output:** recommended crop, confidence, top 3 candidates and model version.
- **Inference:** loaded on first use, cached in memory and scored with `predict_proba`.

> **Current integration status:** the model works through the FastAPI endpoint, but the Spring Boot client calls a different path and request format. The web app therefore uses the rule-based fallback.

### Rice Leaf Disease Detection

- **Model:** MobileNetV2 with ImageNet pretrained weights, partially fine-tuned in PyTorch.
- **Classes:** Bacterial Leaf Blight, Brown Spot, Healthy Rice Leaf, Leaf Blast, Leaf scald, Narrow Brown Leaf Spot, Rice Hispa, Sheath Blight.
- **Input:** JPG, PNG or WEBP up to 5 MB, padded to 160×160 and normalised.
- **Output:** predicted class, softmax score, top 3 classes, model version and warning. Scores below 0.65 are flagged as low confidence.
- **Inference:** preloaded at startup when available and run on CPU.

Evaluation files are in [`artifacts/rice_disease_finetuning/`](python-ai-service/artifacts/rice_disease_finetuning/). Results from a test split do not establish accuracy in field conditions.

## 🗄️ Database and Security

- **Data:** PostgreSQL (hosted on Neon), accessed through Spring Data JPA and Hibernate. Flyway owns the schema and Hibernate only validates it.
- **Access:** stateless Spring Security with JWT, BCrypt password hashing and `FARMER` / `ADMIN` role checks. Public sign-up cannot assign `ADMIN`.
- **Password reset:** time-limited OTP and reset token, stored as hashes, with attempt limits, rate limiting and a generic response for unknown emails.
- **Hardening:** explicit CORS origins, upload validation and size limits.

## ☁️ Deployment

| Component | Platform | Configuration |
|---|---|---|
| Frontend | Vercel | Root `frontend`, build `npm run build`, output `dist`, set `VITE_API_BASE_URL` |
| Backend | Render (Docker) | Root `backend/backend`; container defaults to port `10000`; health check `/actuator/health` |
| AI service | Render (Python) | Root `python-ai-service`; start with `uvicorn app.main:app --host 0.0.0.0 --port $PORT` |
| Database | Neon | `DB_URL=jdbc:postgresql://<host>/<database>?sslmode=require` |

In production, point `AI_SERVICE_URL` at the deployed AI service, set `AI_SERVICE_ENABLED=true` and set `CORS_ALLOWED_ORIGINS` to the Vercel origin.

- Free-tier instances may take a while to answer the first request after being idle.
- Uploaded files are written to local disk, so they are lost on redeploy unless persistent storage is attached.
- Gemini, mandi data and email depend on valid credentials and provider availability.

## 📸 Screenshots

| Home Page | Farmer Dashboard |
|:---:|:---:|
| 🖼️ *Screenshot coming soon* | 🖼️ *Screenshot coming soon* |
| **Crop Recommendation** | **Rice Disease Detection** |
| 🖼️ *Screenshot coming soon* | 🖼️ *Screenshot coming soon* |
| **Weather Insights** | **Mandi Prices** |
| 🖼️ *Screenshot coming soon* | 🖼️ *Screenshot coming soon* |
| **AI Farming Assistant** | **Admin Dashboard** |
| 🖼️ *Screenshot coming soon* | 🖼️ *Screenshot coming soon* |

## 🔭 Future Improvements

- Connect the backend to the RandomForest crop endpoint.
- Save rice predictions to the farmer's history.
- Move uploads to persistent object storage.
- Add CI for tests and builds.
- Validate the rice model on field photographs.

## 👤 Author

**Dibyajeet Mishra**<br/>
MCA Student | Java Full Stack Developer

[GitHub](https://github.com/mishra-1234) • [LinkedIn](https://linkedin.com/in/dibyajeet-mishra-2332682b9)

## 🙏 Acknowledgements

Thanks to the communities behind Spring, React, Vite, Tailwind CSS, FastAPI, scikit-learn, PyTorch and PostgreSQL, and to Google Gemini, Open-Meteo, Data.gov.in, Neon, Render and Vercel.

Datasets: [Crop Recommendation Dataset](https://www.kaggle.com/datasets/atharvaingle/crop-recommendation-dataset) by Atharva Ingle (Apache 2.0) and RiceyLeafDisease, DOI [10.17632/t46kkgh2yw.1](https://doi.org/10.17632/t46kkgh2yw.1) (CC BY 4.0).

## 📄 License

No license has been specified for this project yet.
