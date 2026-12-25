package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSensor;

import lombok.Getter;
import lombok.experimental.Accessors;
import org.springframework.context.ApplicationEvent;

@Getter
@Accessors(fluent = true, chain = true)
public class LightSensorEvent extends ApplicationEvent {
    private final int light;

    public LightSensorEvent(Object source, int light) {
        super(source);
        this.light = light;
    }
}
