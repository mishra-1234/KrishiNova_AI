ALTER TABLE users
    ADD COLUMN IF NOT EXISTS profile_photo_file VARCHAR(255),
    ADD COLUMN IF NOT EXISTS profile_photo_content_type VARCHAR(100);
