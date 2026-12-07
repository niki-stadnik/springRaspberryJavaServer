package net.github.nikistadnik.springRaspberryJavaServer.service;

import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSwitch.LightSwitchService;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence.LightChangeEvent;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence.PresenceChangedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicReferenceArray;

@Slf4j
@Service
public class AutoLightsService {
    //todo auto status get and set to db

    private static final int ROOM_COUNT = 5;
    private static final int[][] ROOM_LIGHTS = {
            {4},        // room 0: livingroom
            {0},        // room 1: bedroom
            {1},        // room 2: bathroom
            {2},        // room 3: kitchen
            {6}         // room 4: hallway
            //{4, 5, 6} // room 4: hallway
    };

    private final TaskScheduler taskScheduler;
    private final LightSwitchService lights;

    private final boolean[] auto = new boolean[ROOM_COUNT];

    private final AtomicReferenceArray<Duration> offDelay = new AtomicReferenceArray<>(ROOM_COUNT);
    private final AtomicReferenceArray<ScheduledFuture<?>> pendingOff = new AtomicReferenceArray<>(ROOM_COUNT);

    public AutoLightsService(TaskScheduler taskScheduler, LightSwitchService lights) {
        this.taskScheduler = taskScheduler;
        this.lights = lights;
        offDelay.set(0, Duration.ofMinutes(10));//livingroom
        offDelay.set(1, Duration.ofMinutes(10));//bedroom
        offDelay.set(2, Duration.ofSeconds(1));//bathroom
        offDelay.set(3, Duration.ofMinutes(1));//kitchen
        offDelay.set(4, Duration.ofMinutes(10));//hallway
        auto[0] = true;
        auto[1] = false;
        auto[2] = true;
        auto[3] = true;
        auto[4] = true;
    }

    public void setOffDelay(int id, Duration delay) {
        if (id < 0 || id >= ROOM_COUNT || delay.isZero() || delay.isNegative()) {
            throw new IllegalArgumentException("bad room or delay");
        }
        offDelay.set(id, delay);
    }

    /**
     * Call this when an occupancy sensor event arrives.
     */
    public void onOccupancy(int id, boolean occupied) {
        if (id < 0 || id >= ROOM_COUNT) {
            log.warn("Occupancy event with invalid room {}", id);
            return;
        }
        if (occupied) {
            cancelPendingOff(id);      // someone is here: abort the timer
            lights.setLight(ROOM_LIGHTS[id][0], true, "auto"); // and make sure the light is on
            //lights.setLights(ROOM_LIGHTS[id], true); // and make sure the light is on
        } else {
            scheduleOff(id);           // room empty: start the countdown
        }
    }

    private void scheduleOff(int id) {
        ScheduledFuture<?> handle = taskScheduler.schedule(() -> {
            try {
                lights.setLight(ROOM_LIGHTS[id][0], false, "auto");
            } catch (Exception e) {
                log.warn("Failed to turn off room: " + id + " " + e);
            }
        }, Instant.now().plus(offDelay.get(id)));

        // atomically store the new handle and get back the old one
        ScheduledFuture<?> old = pendingOff.getAndSet(id, handle);
        if (old != null) {
            old.cancel(false);
        }
    }

    private void cancelPendingOff(int id) {
        ScheduledFuture<?> old = pendingOff.getAndSet(id, null);
        if (old != null) {
            old.cancel(false);
        }
    }


    @EventListener
    private void handleLightChange(LightChangeEvent event) {
        autoChangeLight(false, event.id(), event.roomOccupancy(), event.motionDetected(), event.stationaryDetected(), event.lightIntensity());
    }

    @EventListener
    private void handlePresenceChange(PresenceChangedEvent event) {
        autoChangeLight(true, event.id(), event.roomOccupancy(), event.motionDetected(), event.stationaryDetected(), event.lightIntensity());
        log.info(Arrays.toString(event.roomOccupancy()));
    }

    private void autoChangeLight(boolean from, int id, boolean[] roomOccupancy, boolean[] motionDetected, boolean[] stationaryDetected, int[] lightIntensity) {
        if (auto[id]) {
            if(from) {
                if (roomOccupancy[id]) {
                    log.info("presence changed in: {} to true", id);
                } else {
                    log.info("presence changed in: {} to false", id);
                }
            }
            switch (id) {
                case 0: //livingroom
                    if (from && lightIntensity[id] == 0) {
                        onOccupancy(id, roomOccupancy[id]);
                    } else if (!from && lightIntensity[id] > 3 || from && !roomOccupancy[id]){
                        onOccupancy(id, false);
                    }
                    break;
                case 1: //bedroom
                    //за тук ще ми трябват и гейтовете за да знам дали е в леглото или на вратата
                    break;
                case 2: //bathroom
                    if (from) {
                        onOccupancy(id, roomOccupancy[id]);
                    }
                    break;
                case 3: //kitchen
                    if (from && lightIntensity[id] <= 1) {
                        onOccupancy(id, roomOccupancy[id]);
                    } else if (!from && lightIntensity[id] > 7 || from && !roomOccupancy[id]){
                        onOccupancy(id, false);
                    }
                    //с гейтовете мога да ползвам същия и за трапезарията
                    break;
                case 4: //hallway
                    if (from) {
                        onOccupancy(id, roomOccupancy[id]);
                    }
                    break;
            }
        }
    }
}