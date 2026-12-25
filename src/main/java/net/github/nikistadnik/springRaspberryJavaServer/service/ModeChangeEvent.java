package net.github.nikistadnik.springRaspberryJavaServer.service;

import lombok.Getter;
import lombok.experimental.Accessors;
import org.springframework.context.ApplicationEvent;

@Getter
@Accessors(fluent = true, chain = true)
public class ModeChangeEvent extends ApplicationEvent {
    private final String mode;
    private final boolean state;

    public ModeChangeEvent(Object source, String mode, boolean state) {
        super(source);
        this.mode = mode;
        this.state = state;
    }
}
