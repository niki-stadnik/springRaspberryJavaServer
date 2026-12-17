-- 1. Remove state columns (these now live in event_log as STATE_CHANGE events)
ALTER TABLE storage
    DROP COLUMN bath_fan,
    DROP COLUMN light_0,
    DROP COLUMN light_1,
    DROP COLUMN light_2,
    DROP COLUMN light_3,
    DROP COLUMN light_4,
    DROP COLUMN light_5,
    DROP COLUMN light_6;

-- 2. Rename sensor columns
ALTER TABLE storage RENAME COLUMN bath_temp_1 TO bath_temp_shaft;
ALTER TABLE storage RENAME COLUMN bath_temp_2 TO bath_temp;
ALTER TABLE storage RENAME COLUMN bath_hum_1  TO bath_hum_shaft;
ALTER TABLE storage RENAME COLUMN bath_hum_2  TO bath_hum;

-- 3. Timestamp: rename, convert to timestamptz, new default
ALTER TABLE storage RENAME COLUMN "timestamp" TO recorded_at;
ALTER TABLE storage ALTER COLUMN recorded_at DROP DEFAULT;
ALTER TABLE storage ALTER COLUMN recorded_at TYPE TIMESTAMPTZ
    USING recorded_at AT TIME ZONE 'UTC';
ALTER TABLE storage ALTER COLUMN recorded_at SET DEFAULT now();
ALTER TABLE storage ALTER COLUMN recorded_at SET NOT NULL;

-- 4. New sensor columns
ALTER TABLE storage
    ADD COLUMN door_lock_pos    REAL,
    ADD COLUMN herb_1_temp      REAL,
    ADD COLUMN herb_1_hum       REAL,
    ADD COLUMN herb_2_temp      REAL,
    ADD COLUMN herb_2_hum       REAL,
    ADD COLUMN lux_livingroom   REAL,
    ADD COLUMN lux_bedroom      REAL,
    ADD COLUMN lux_kitchen      REAL,
    ADD COLUMN lux_hallway      REAL,
    ADD COLUMN lux_outside      REAL;

-- 5. Rename table and its generated objects (cosmetic)
ALTER TABLE storage RENAME TO sensor_snapshot;
ALTER INDEX storage_pkey RENAME TO sensor_snapshot_pkey;
ALTER SEQUENCE storage_id_seq RENAME TO sensor_snapshot_id_seq;

-- 6. Index for time queries
CREATE INDEX idx_snapshot_time ON sensor_snapshot (recorded_at DESC);