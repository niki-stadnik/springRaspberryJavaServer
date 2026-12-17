package net.github.nikistadnik.springRaspberryJavaServer.eventLog;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "event_log")
public class EventLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "device_id", nullable = false)
    private String deviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventType eventType;

    @Column(nullable = false)
    private String actor;

    private String attribute;

    @Column(name = "old_value")
    private String oldValue;

    @Column(name = "new_value")
    private String newValue;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> details;

    protected EventLog() {}

    public EventLog(Instant occurredAt, String deviceId, EventType eventType, String actor,
                    String attribute, String oldValue, String newValue, Map<String, Object> details) {
        this.occurredAt = occurredAt;
        this.deviceId = deviceId;
        this.eventType = eventType;
        this.actor = actor;
        this.attribute = attribute;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.details = details;
    }

    public Long getId() {
        return id;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public EventType getEventType() {
        return eventType;
    }

    public String getActor() {
        return actor;
    }

    public String getAttribute() {
        return attribute;
    }

    public String getOldValue() {
        return oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}