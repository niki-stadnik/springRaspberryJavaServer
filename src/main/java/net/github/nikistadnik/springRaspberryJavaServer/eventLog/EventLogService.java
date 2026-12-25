package net.github.nikistadnik.springRaspberryJavaServer.eventLog;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EventLogService {

    private final EventLogRepository repo;

    // key: deviceId + "|" + attribute  ->  last known value
    private final Map<String, String> lastKnown = new ConcurrentHashMap<>();

    public EventLogService(EventLogRepository repo) {
        this.repo = repo;
    }

    /** Load the last logged state, so a restart doesn't log everything again. */
    @EventListener(ApplicationReadyEvent.class)
    void seedLastKnown() {
        repo.findStateAt(Instant.now()).forEach(e ->
                lastKnown.put(key(e.getDeviceId(), e.getAttribute()), e.getNewValue()));
    }

    /** Logs only if the value actually changed. Returns true if an event was written. */
    public boolean stateChange(String deviceId, String attribute, String newValue, String actor) {
        return stateChange(deviceId, attribute, newValue, actor, Instant.now(), null);
    }

    public boolean stateChange(String deviceId, String attribute, String newValue, String actor, Instant at, Map<String, Object> details) {
        String old = lastKnown.put(key(deviceId, attribute), newValue);
        if (Objects.equals(old, newValue)) {
            return false;                       // no real change
        }
        repo.save(new EventLog(at, deviceId, EventType.STATE_CHANGE, actor, attribute, old, newValue, details));
        return true;
    }

    public boolean stateChangeFail(String deviceId, String attribute, String newValue, String actor, Instant at, Map<String, Object> details) {
        String old = lastKnown.put(key(deviceId, attribute), newValue);
        repo.save(new EventLog(at, deviceId, EventType.STATE_CHANGE_FAIL, actor, attribute, old, newValue, details));
        return true;
    }

    /** One-off events with no state: doorbell, button press, RFID unlock... never deduped. */
    public void event(String deviceId, EventType type, String actor, Map<String, Object> details) {
        repo.save(new EventLog(Instant.now(), deviceId, type, actor, null, null, null, details));
    }

    public void settingsChange(String actor, String attribute, String oldValue, String newValue, Map<String, Object> details) {
        repo.save(new EventLog(Instant.now(), "system", EventType.SETTING_CHANGE, actor, attribute, oldValue, newValue, details));
    }
    public void modeChange(String actor, String attribute, String oldValue, String newValue, Map<String, Object> details) {
        repo.save(new EventLog(Instant.now(), "system", EventType.MODE_CHANGE, actor, attribute, oldValue, newValue, details));
    }

    private static String key(String deviceId, String attribute) {
        return deviceId + "|" + attribute;
    }
}


/*
// UI toggles a light
eventLog.stateChange("light_kitchen", "power", "on", "ui:" + username);

// presence logic turns it on
eventLog.stateChange("light_kitchen", "power", "on", "presence",
                     Instant.now(), Map.of("trigger", "occupancy_kitchen"));

// doorbell press
eventLog.event("doorbell", EventType.DOORBELL, "system", null);

// RFID unlock, with the tag recorded
eventLog.event("rfid_reader", EventType.RFID_UNLOCK, "rfid", Map.of("tag", tagId));

// Setting change
eventLog.settingsChange("webUI", "presence.config.livingroom", null, null, Map.of("oldValue", old, "newValue", configLivingroom));
 */