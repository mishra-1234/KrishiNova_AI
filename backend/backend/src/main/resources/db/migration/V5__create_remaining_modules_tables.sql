CREATE TABLE IF NOT EXISTS farm_activities (
    id BIGSERIAL PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT NOT NULL,
    crop_cycle_id BIGINT,
    title VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    activity_type VARCHAR(40) NOT NULL,
    scheduled_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_activity_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_activity_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE CASCADE,
    CONSTRAINT fk_activity_cycle FOREIGN KEY (crop_cycle_id) REFERENCES crop_cycles (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_activity_farmer_date ON farm_activities (farmer_id, scheduled_date);

CREATE TABLE IF NOT EXISTS expenses (
    id BIGSERIAL PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT NOT NULL,
    crop_cycle_id BIGINT,
    category VARCHAR(30) NOT NULL,
    amount NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    expense_date DATE NOT NULL,
    description VARCHAR(300),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_expense_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_expense_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE CASCADE,
    CONSTRAINT fk_expense_cycle FOREIGN KEY (crop_cycle_id) REFERENCES crop_cycles (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_expense_farmer_date ON expenses (farmer_id, expense_date);

CREATE TABLE IF NOT EXISTS incomes (
    id BIGSERIAL PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT NOT NULL,
    crop_cycle_id BIGINT,
    amount NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    quantity DOUBLE PRECISION NOT NULL CHECK (quantity > 0),
    sale_date DATE NOT NULL,
    description VARCHAR(300),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_income_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_income_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE CASCADE,
    CONSTRAINT fk_income_cycle FOREIGN KEY (crop_cycle_id) REFERENCES crop_cycles (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_income_farmer_date ON incomes (farmer_id, sale_date);

CREATE TABLE IF NOT EXISTS mandi_prices (
    id BIGSERIAL PRIMARY KEY,
    crop_name VARCHAR(100) NOT NULL,
    market_name VARCHAR(120) NOT NULL,
    state VARCHAR(100) NOT NULL,
    district VARCHAR(100) NOT NULL,
    min_price NUMERIC(12, 2) NOT NULL,
    max_price NUMERIC(12, 2) NOT NULL,
    modal_price NUMERIC(12, 2) NOT NULL,
    price_unit VARCHAR(30) NOT NULL,
    recorded_date DATE NOT NULL,
    source VARCHAR(100) NOT NULL,
    last_updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_mandi_crop_state_dist ON mandi_prices (crop_name, state, district);
CREATE INDEX IF NOT EXISTS idx_mandi_recorded_date ON mandi_prices (recorded_date);

CREATE TABLE IF NOT EXISTS government_schemes (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE,
    description VARCHAR(800) NOT NULL,
    eligibility VARCHAR(500) NOT NULL,
    benefits VARCHAR(500) NOT NULL,
    required_documents VARCHAR(400) NOT NULL,
    application_link VARCHAR(300),
    state_applicability VARCHAR(120) NOT NULL,
    source VARCHAR(80) NOT NULL,
    verified_current BOOLEAN NOT NULL DEFAULT FALSE,
    last_verified_date DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_schemes_state ON government_schemes (state_applicability);

INSERT INTO government_schemes (name, description, eligibility, benefits, required_documents, application_link, state_applicability, source, verified_current, last_verified_date)
VALUES
    ('PM-KISAN (Reference Summary)', 'Central income support reference entry. Verify current status and portal links with official government sources before applying.', 'Small and marginal landholding farmer families per official scheme criteria.', 'Periodic direct income support installments.', 'Aadhaar, Landholding records, Bank passbook', NULL, 'All India', 'REFERENCE_SEED_UNVERIFIED', FALSE, NULL),
    ('PMFBY Crop Insurance (Reference Summary)', 'Crop insurance reference entry covering yield loss risks. Verify active notification windows with state agriculture department.', 'Farmers growing notified crops in notified areas.', 'Insurance coverage against natural calamities, pests, and diseases.', 'Land record / tenancy agreement, Aadhaar, Sowing certificate', NULL, 'All India', 'REFERENCE_SEED_UNVERIFIED', FALSE, NULL),
    ('Soil Health Card Scheme (Reference Summary)', 'Soil testing and nutrient advisory reference entry. Check nearest district soil testing lab availability.', 'All agricultural landholders.', 'Periodic soil nutrient status report and fertilizer guidance.', 'Farmer ID / Aadhaar, Land plot details', NULL, 'All India', 'REFERENCE_SEED_UNVERIFIED', FALSE, NULL)
ON CONFLICT (name) DO NOTHING;

CREATE TABLE IF NOT EXISTS notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(600) NOT NULL,
    notification_type VARCHAR(30) NOT NULL DEFAULT 'INFO',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_notif_user_read ON notifications (user_id, is_read);

CREATE TABLE IF NOT EXISTS assistant_messages (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    language VARCHAR(30) NOT NULL,
    user_message VARCHAR(2000) NOT NULL,
    assistant_reply VARCHAR(4000) NOT NULL,
    provider_source VARCHAR(60) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assistant_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_assistant_user_created ON assistant_messages (user_id, created_at);
