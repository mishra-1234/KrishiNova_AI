CREATE TABLE IF NOT EXISTS farms (
    id BIGSERIAL PRIMARY KEY,
    farm_name VARCHAR(120) NOT NULL,
    land_area DOUBLE PRECISION NOT NULL CHECK (land_area > 0),
    land_unit VARCHAR(20) NOT NULL,
    soil_type VARCHAR(30) NOT NULL,
    irrigation_type VARCHAR(30) NOT NULL,
    state VARCHAR(100) NOT NULL,
    district VARCHAR(100) NOT NULL,
    village VARCHAR(100) NOT NULL,
    farmer_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_farms_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_farms_farmer_id ON farms (farmer_id);
