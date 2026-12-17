CREATE TABLE device (
                        id    TEXT PRIMARY KEY,
                        kind  TEXT NOT NULL,      -- light, led_strip, fan, lock, door, occupancy, input, sensor
                        room  TEXT
);

CREATE TABLE event_log (
                           id          BIGSERIAL PRIMARY KEY,
                           occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                           device_id   TEXT NOT NULL REFERENCES device(id),
                           event_type  TEXT NOT NULL,   -- STATE_CHANGE, DOORBELL, BUTTON_PRESS, RFID_UNLOCK, SETTING_CHANGE
                           actor       TEXT NOT NULL,   -- 'ui:<user>', 'rfid', 'button', 'presence', 'schedule', 'system'
                           attribute   TEXT,            -- 'power', 'brightness', 'position', ...
                           old_value   TEXT,
                           new_value   TEXT,
                           details     JSONB
);

CREATE INDEX idx_event_time  ON event_log (occurred_at DESC);
CREATE INDEX idx_event_state ON event_log (device_id, attribute, occurred_at DESC);

-- Controllable / stateful devices
INSERT INTO device (id, kind, room) VALUES
                                        ('light_bedroom', 'light', 'bedroom'),
                                        ('light_bathroom', 'light', 'bathroom'),
                                        ('light_kitchen', 'light', 'kitchen'),
                                        ('light_diningroom', 'light', 'diningroom'),
                                        ('light_livingroom', 'light', 'livingroom'),
                                        ('light_balcony', 'light', 'balcony'),
                                        ('light_hallway', 'light', 'hallway'),
                                        ('led_strip_bathroom', 'led_strip', 'bathroom'),
                                        ('led_strip_kitchen', 'led_strip', 'kitchen'),
                                        ('bathroom_fan', 'fan', 'bathroom'),
                                        ('grow_light', 'light', 'diningroom'),
                                        ('water_pump', 'pump', 'diningroom'),
                                        ('door_lock', 'door', 'hallway'),
                                        ('door_state', 'door', 'hallway'),
                                        ('occupancy_bedroom', 'occupancy', 'bedroom'),
                                        ('occupancy_bathroom', 'occupancy', 'bathroom'),
                                        ('occupancy_kitchen', 'occupancy', 'kitchen'),
                                        ('occupancy_livingroom', 'occupancy', 'livingroom'),
                                        ('occupancy_hallway', 'occupancy', 'hallway'),
                                        ('doorbell', 'input', 'outside'),
                                        ('unlock_button', 'input', 'hallway'),
                                        ('rfid_reader', 'input', 'outside'),
                                        ('system', 'system', NULL);