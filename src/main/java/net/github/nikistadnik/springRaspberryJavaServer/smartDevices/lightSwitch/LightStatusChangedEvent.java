package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSwitch;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.springframework.context.ApplicationEvent;

@Getter
@Accessors(fluent = true, chain = true)
public class LightStatusChangedEvent extends ApplicationEvent {
    private final int light;
    private final boolean state;
    private final String actor;

    public LightStatusChangedEvent(Object source, int light, boolean state, String actor) {
        super(source);
        this.light = light;
        this.state = state;
        this.actor = actor;
    }

}