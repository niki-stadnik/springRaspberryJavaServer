package net.github.nikistadnik.springRaspberryJavaServer.service;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.eventLog.EventLogService;
import net.github.nikistadnik.springRaspberryJavaServer.model.ModesFromClientModel;
import net.github.nikistadnik.springRaspberryJavaServer.model.ModesToClientModel;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSensor.LightSensorService;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSwitch.LightStatusChangedEvent;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSwitch.LightSwitchCommandModel;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSwitch.LightSwitchService;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence.PresenceChangedEvent;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence.PresenceService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.concurrent.ScheduledFuture;

@Slf4j
@Service
@Accessors(fluent = true)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
public class ModeSelectorService {

    private final LightSwitchService lights;
    private final PresenceService presenceService;
    private final LightSensorService outsideLight;
    private final TaskScheduler taskScheduler;
    private final ApplicationEventPublisher eventPublisher;
    private final EventLogService eventLog;
    private final SimpMessageSendingOperations messaging;

    private static final ZoneId ZONE = ZoneId.of("Europe/Sofia");
    private ScheduledFuture<?> scheduledTask;
    private static boolean nightModeAuto = true;
    private static LocalTime nightEndTime = LocalTime.of(9, 0);

    @Getter
    @Setter
    private boolean nightMode = false;
    @Getter
    @Setter
    private boolean theatreMode = false;

    public ModeSelectorService(LightSwitchService lights, PresenceService presenceService, LightSensorService outsideLight, TaskScheduler taskScheduler, ApplicationEventPublisher eventPublisher, EventLogService eventLog, SimpMessageSendingOperations messaging) {
        this.lights = lights;
        this.presenceService = presenceService;
        this.outsideLight = outsideLight;
        this.taskScheduler = taskScheduler;
        this.eventPublisher = eventPublisher;
        this.eventLog = eventLog;
        this.messaging = messaging;
        updateNightTime();
    }

    private boolean bedroomLightOffedLastManually = false;

    @EventListener
    @Async
    protected void lightStatusChanged(LightStatusChangedEvent event) {
        if (!event.actor().equals("auto")) {
            if (event.state()) {
                bedroomLightOffedLastManually = false;
                nightModeToggle("auto", false);
            } else if (event.light() == 0) {
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                boolean allOff = true;
                for (int i = 0; i < 7; i++) {
                    if (lights.isLightOn(i)) {
                        allOff = false;
                        break;
                    }
                }
                if (allOff) {
                    bedroomLightOffedLastManually = true;
                    nightModeCheck();
                }
            }
        }
    }

    @EventListener
    @Async
    protected void occupancyStatusChanged(PresenceChangedEvent event) {
        nightModeCheck();
    }

    private void nightModeCheck() {
        boolean onlyBedroomOccupied = true;
        for (int i = 0; i < 5; i++) {
            if (i != 1 && presenceService.roomOccupancy()[i]) {
                onlyBedroomOccupied = false;
                break;
            }
            if (i == 1 && !presenceService.roomOccupancy()[i]) {
                onlyBedroomOccupied = false;
                break;
            }
        }
        if (bedroomLightOffedLastManually && onlyBedroomOccupied) {
            nightModeToggle("auto", true);
        } else if (!onlyBedroomOccupied && outsideLight.lightSensorValue() > 300) {
            nightModeToggle("auto", false);
        }
    }

    //partial night mode, that only looks and controls bedroom, hallway and bathroom (for more than one person)
    //using the @EnableScheduling in main, this creates a task that is calling "scheduledNightModeTask" at given time.
    public synchronized void updateNightTime() {
        if (scheduledTask != null) {
            scheduledTask.cancel(false);
        }
        String cron = String.format("%d %d %d * * *",
                nightEndTime.getSecond(), nightEndTime.getMinute(), nightEndTime.getHour());
        scheduledTask = taskScheduler.schedule(this::scheduledNightModeTask, new CronTrigger(cron, ZONE));
    }

    private void scheduledNightModeTask() {
        if (nightModeAuto) {
            nightModeToggle("auto", false);
        }
    }

    public void setMode(ModesFromClientModel request) {
        log.info("Mode Change: " + request);
        if (request.mode().equals("nightMode")) {
            nightModeToggle("webUI", request.state());
        }

    }

    public ModesToClientModel modesStatus() {
        ModesToClientModel status = new ModesToClientModel();
        status.nightMode(nightMode);
        return status;
    }

    private void nightModeToggle(String actor, boolean state) {
        if (state != nightMode) {
            boolean old = nightMode;
            nightMode = state;
            messaging.convertAndSend("/topic/modes", new ModesToClientModel(nightMode));
            eventPublisher.publishEvent(new ModeChangeEvent(this, "nightMode", nightMode));
            eventLog.modeChange(actor, "mode.night", String.valueOf(old), String.valueOf(nightMode), null);
        }
    }

}
