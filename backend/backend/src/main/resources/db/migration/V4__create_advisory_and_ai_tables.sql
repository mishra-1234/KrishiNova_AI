CREATE TABLE IF NOT EXISTS crop_recommendations (
    id BIGSERIAL PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT,
    soil_ph DOUBLE PRECISION NOT NULL,
    nitrogen DOUBLE PRECISION NOT NULL,
    phosphorus DOUBLE PRECISION NOT NULL,
    potassium DOUBLE PRECISION NOT NULL,
    temperature DOUBLE PRECISION NOT NULL,
    humidity DOUBLE PRECISION NOT NULL,
    rainfall DOUBLE PRECISION NOT NULL,
    season VARCHAR(30) NOT NULL,
    irrigation_available BOOLEAN NOT NULL,
    source VARCHAR(50) NOT NULL,
    recommendations_json TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_crop_rec_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_crop_rec_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_crop_rec_farmer_id ON crop_recommendations (farmer_id);

CREATE TABLE IF NOT EXISTS yield_predictions (
    id BIGSERIAL PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT NOT NULL,
    crop_id BIGINT NOT NULL,
    cultivated_area DOUBLE PRECISION NOT NULL,
    irrigation_type VARCHAR(30) NOT NULL,
    sowing_date DATE NOT NULL,
    estimated_yield DOUBLE PRECISION NOT NULL,
    yield_unit VARCHAR(30) NOT NULL,
    prediction_confidence DOUBLE PRECISION,
    source VARCHAR(50) NOT NULL,
    factors_json TEXT NOT NULL,
    suggestions_json TEXT NOT NULL,
    limitations VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_yield_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_yield_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE CASCADE,
    CONSTRAINT fk_yield_crop FOREIGN KEY (crop_id) REFERENCES crops (id)
);

CREATE INDEX IF NOT EXISTS idx_yield_farmer_id ON yield_predictions (farmer_id);

CREATE TABLE IF NOT EXISTS disease_detections (
    id BIGSERIAL PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT,
    crop_name VARCHAR(100),
    original_file_name VARCHAR(255) NOT NULL,
    stored_file_path VARCHAR(500) NOT NULL,
    disease_name VARCHAR(150) NOT NULL,
    confidence DOUBLE PRECISION,
    symptoms VARCHAR(1000),
    severity VARCHAR(50),
    treatment_recommendations VARCHAR(1500),
    detected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_disease_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_disease_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_disease_farmer_id ON disease_detections (farmer_id);

CREATE TABLE IF NOT EXISTS fertilizer_recommendations (
    id BIGSERIAL PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT,
    crop_name VARCHAR(100) NOT NULL,
    nitrogen DOUBLE PRECISION NOT NULL,
    phosphorus DOUBLE PRECISION NOT NULL,
    potassium DOUBLE PRECISION NOT NULL,
    soil_ph DOUBLE PRECISION NOT NULL,
    cultivated_area DOUBLE PRECISION NOT NULL,
    fertilizer_name VARCHAR(150) NOT NULL,
    npk_composition VARCHAR(60) NOT NULL,
    suggested_quantity DOUBLE PRECISION NOT NULL,
    unit VARCHAR(30) NOT NULL,
    application_method VARCHAR(300) NOT NULL,
    application_timing VARCHAR(300) NOT NULL,
    precautions VARCHAR(500) NOT NULL,
    explanation VARCHAR(800) NOT NULL,
    source VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_fert_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_fert_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_fert_farmer_id ON fertilizer_recommendations (farmer_id);

CREATE TABLE IF NOT EXISTS irrigation_recommendations (
    id BIGSERIAL PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT,
    crop_name VARCHAR(100) NOT NULL,
    soil_type VARCHAR(30) NOT NULL,
    soil_moisture DOUBLE PRECISION NOT NULL,
    temperature DOUBLE PRECISION NOT NULL,
    humidity DOUBLE PRECISION NOT NULL,
    rainfall DOUBLE PRECISION NOT NULL,
    cultivated_area DOUBLE PRECISION NOT NULL,
    irrigation_type VARCHAR(30) NOT NULL,
    suggested_water_liters_per_acre DOUBLE PRECISION NOT NULL,
    irrigation_frequency_days INTEGER NOT NULL,
    irrigation_needed_now BOOLEAN NOT NULL,
    explanation VARCHAR(800) NOT NULL,
    limitations VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_irrig_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_irrig_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_irrig_farmer_id ON irrigation_recommendations (farmer_id);
