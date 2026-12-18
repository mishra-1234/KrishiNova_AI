CREATE TABLE IF NOT EXISTS soil_records (
    id BIGSERIAL PRIMARY KEY,
    farm_id BIGINT NOT NULL,
    soil_type VARCHAR(30) NOT NULL,
    ph_value DOUBLE PRECISION NOT NULL CHECK (ph_value >= 0 AND ph_value <= 14),
    nitrogen DOUBLE PRECISION NOT NULL CHECK (nitrogen >= 0),
    phosphorus DOUBLE PRECISION NOT NULL CHECK (phosphorus >= 0),
    potassium DOUBLE PRECISION NOT NULL CHECK (potassium >= 0),
    organic_carbon DOUBLE PRECISION CHECK (organic_carbon IS NULL OR organic_carbon >= 0),
    electrical_conductivity DOUBLE PRECISION CHECK (electrical_conductivity IS NULL OR electrical_conductivity >= 0),
    moisture DOUBLE PRECISION CHECK (moisture IS NULL OR (moisture >= 0 AND moisture <= 100)),
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_soil_records_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_soil_records_farm_id ON soil_records (farm_id);
CREATE INDEX IF NOT EXISTS idx_soil_records_recorded_at ON soil_records (recorded_at);

CREATE TABLE IF NOT EXISTS crops (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    category VARCHAR(60) NOT NULL,
    scientific_name VARCHAR(150),
    growing_season VARCHAR(30) NOT NULL,
    suitable_soil_types VARCHAR(200) NOT NULL,
    min_temperature_c DOUBLE PRECISION NOT NULL,
    max_temperature_c DOUBLE PRECISION NOT NULL,
    min_ph DOUBLE PRECISION NOT NULL,
    max_ph DOUBLE PRECISION NOT NULL,
    water_requirement VARCHAR(100) NOT NULL,
    growth_duration_days INTEGER NOT NULL,
    baseline_yield_per_acre DOUBLE PRECISION NOT NULL,
    description VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_crops_season ON crops (growing_season);

INSERT INTO crops (name, category, scientific_name, growing_season, suitable_soil_types, min_temperature_c, max_temperature_c, min_ph, max_ph, water_requirement, growth_duration_days, baseline_yield_per_acre, description)
VALUES
    ('Rice', 'Cereal', 'Oryza sativa', 'KHARIF', 'ALLUVIAL,CLAY,LOAMY', 20.0, 35.0, 5.5, 7.0, 'High (1200-1500 mm)', 120, 18.0, 'Staple cereal suited for warm humid monsoon regions with water-retentive soils.'),
    ('Wheat', 'Cereal', 'Triticum aestivum', 'RABI', 'ALLUVIAL,LOAMY,CLAY', 10.0, 25.0, 6.0, 7.5, 'Moderate (450-650 mm)', 125, 16.0, 'Cool-season cereal crop thriving in fertile well-drained loamy soils.'),
    ('Maize', 'Cereal', 'Zea mays', 'KHARIF', 'ALLUVIAL,LOAMY,RED,BLACK', 18.0, 32.0, 5.5, 7.5, 'Moderate (500-800 mm)', 100, 15.0, 'Versatile cereal crop needing well-drained soils without waterlogging.'),
    ('Cotton', 'Fiber', 'Gossypium hirsutum', 'KHARIF', 'BLACK,ALLUVIAL,RED', 21.0, 35.0, 6.0, 8.0, 'Moderate (600-900 mm)', 160, 8.0, 'Warm-season fiber crop well suited to deep black cotton soils.'),
    ('Chickpea', 'Pulse', 'Cicer arietinum', 'RABI', 'BLACK,ALLUVIAL,LOAMY,SANDY', 12.0, 28.0, 6.0, 8.0, 'Low to Moderate (300-450 mm)', 105, 7.0, 'Nitrogen-fixing rabi pulse suitable for residual soil moisture.'),
    ('Groundnut', 'Oilseed', 'Arachis hypogaea', 'KHARIF', 'SANDY,LOAMY,RED', 22.0, 34.0, 6.0, 7.0, 'Moderate (500-700 mm)', 110, 9.0, 'Oilseed crop preferring light well-aerated sandy loam soils.'),
    ('Mustard', 'Oilseed', 'Brassica juncea', 'RABI', 'ALLUVIAL,LOAMY,SANDY', 10.0, 25.0, 6.0, 7.5, 'Low to Moderate (250-400 mm)', 115, 6.5, 'Cool-season oilseed crop well adapted to northern and eastern plains.'),
    ('Potato', 'Vegetable', 'Solanum tuberosum', 'RABI', 'LOAMY,SANDY,ALLUVIAL', 12.0, 24.0, 5.2, 6.8, 'Moderate (500-700 mm)', 95, 85.0, 'High-value tuber crop requiring loose friable well-drained soil.'),
    ('Tomato', 'Vegetable', 'Solanum lycopersicum', 'ZAID', 'LOAMY,RED,ALLUVIAL', 18.0, 30.0, 6.0, 7.0, 'Moderate (400-600 mm)', 90, 95.0, 'Warm-season horticultural crop responsive to drip irrigation.'),
    ('Sugarcane', 'Cash Crop', 'Saccharum officinarum', 'PERENNIAL', 'ALLUVIAL,BLACK,LOAMY', 20.0, 36.0, 6.0, 7.8, 'High (1500-2200 mm)', 330, 320.0, 'Long-duration tropical crop requiring deep fertile soil and reliable irrigation.')
ON CONFLICT (name) DO NOTHING;

CREATE TABLE IF NOT EXISTS crop_cycles (
    id BIGSERIAL PRIMARY KEY,
    farm_id BIGINT NOT NULL,
    crop_id BIGINT NOT NULL,
    sowing_date DATE NOT NULL,
    expected_harvest_date DATE NOT NULL,
    actual_harvest_date DATE,
    cultivated_area DOUBLE PRECISION NOT NULL CHECK (cultivated_area > 0),
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    expected_yield DOUBLE PRECISION CHECK (expected_yield IS NULL OR expected_yield >= 0),
    actual_yield DOUBLE PRECISION CHECK (actual_yield IS NULL OR actual_yield >= 0),
    yield_unit VARCHAR(30) DEFAULT 'QUINTAL',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_crop_cycles_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE CASCADE,
    CONSTRAINT fk_crop_cycles_crop FOREIGN KEY (crop_id) REFERENCES crops (id)
);

CREATE INDEX IF NOT EXISTS idx_crop_cycles_farm_id ON crop_cycles (farm_id);
CREATE INDEX IF NOT EXISTS idx_crop_cycles_crop_id ON crop_cycles (crop_id);
CREATE INDEX IF NOT EXISTS idx_crop_cycles_status ON crop_cycles (status);
