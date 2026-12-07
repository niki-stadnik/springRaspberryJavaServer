package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence;

import lombok.Getter;
import lombok.experimental.Accessors;
import org.springframework.context.ApplicationEvent;

@Accessors(fluent = true)
@Getter
public class PresenceChangedEvent extends ApplicationEvent {
    private final int id;
    private final boolean[] roomOccupancy;
    private final boolean[] motionDetected;
    private final boolean[] stationaryDetected;
    private  final int[] lightIntensity;

    public PresenceChangedEvent(int id, boolean[] roomOccupancy, boolean[] motionDetected, boolean[] stationaryDetected, int[] lightIntensity) {
        super(id);
        this.id = id;
        this.roomOccupancy = roomOccupancy;
        this.motionDetected = motionDetected;
        this.stationaryDetected = stationaryDetected;
        this.lightIntensity = lightIntensity;
    }
}
