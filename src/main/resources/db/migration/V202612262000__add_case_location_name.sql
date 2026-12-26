-- The place as the farmer typed it. location_exact is FALSE when latitude/longitude were looked up from the
-- place name (upazila or district centre) instead of measured by the phone. Older cases all came from GPS.
ALTER TABLE disease_cases
    ADD COLUMN location_name VARCHAR(200);
ALTER TABLE disease_cases
    ADD COLUMN location_exact BOOLEAN NOT NULL DEFAULT TRUE;
