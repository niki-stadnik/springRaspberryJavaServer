package net.github.nikistadnik.springRaspberryJavaServer.service;

import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.bathroomLEDstrip.BathroomLEDstripService;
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
    private final BathroomLEDstripService bathroomLEDstrip;

    private final boolean[] auto = new boolean[ROOM_COUNT];

    private final AtomicReferenceArray<Duration> offDelay = new AtomicReferenceArray<>(ROOM_COUNT);
    private final AtomicReferenceArray<ScheduledFuture<?>> pendingOff = new AtomicReferenceArray<>(ROOM_COUNT);

    public AutoLightsService(TaskScheduler taskScheduler, LightSwitchService lights, BathroomLEDstripService bathroomLEDstrip) {
        this.taskScheduler = taskScheduler;
        this.lights = lights;
        this.bathroomLEDstrip = bathroomLEDstrip;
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


    //when called, if occupied, it lights a light, else this method schedules a timer to turn off the light in the specified room after a delay
    //if the room gets occupied, while the timer is running, the timer is canceled
    public void onOccupancy(int id, boolean state, String reason) {
        log.info("onOccupancy id: {}, state: {}, reason: {}", id, state, reason);
        if (id < 0 || id >= ROOM_COUNT) {
            log.warn("Occupancy event with invalid room {}", id);
            return;
        }
        if (state) {
            boolean existed = cancelPendingOff(id);      // someone is here: abort the timer
            if (existed) {
                reason = reason + " (pending off canceled)";
                log.info("Pending off canceled!");
            }
            lights.setLight(ROOM_LIGHTS[id][0], true, "auto", reason); // and make sure the light is on
            //lights.setLights(ROOM_LIGHTS[id], true); // and make sure the light is on
        } else {
            scheduleOff(id, reason);           // room empty or lit: start the countdown
        }
    }

    private void scheduleOff(int id, String reason) {
        ScheduledFuture<?> test = pendingOff.get(id);
        if (test != null) {
            log.info("Pending off already scheduled for room: " + id);
            return;
        }
        ScheduledFuture<?> handle = taskScheduler.schedule(() -> {
            try {
                lights.setLight(ROOM_LIGHTS[id][0], false, "auto", reason);
            } catch (Exception e) {
                log.warn("Failed to turn off room: " + id + " " + e);
            }
        }, Instant.now().plus(offDelay.get(id)));
        log.info("Scheduled off for room: " + id);

        // atomically store the new handle and get back the old one
        ScheduledFuture<?> old = pendingOff.getAndSet(id, handle);
        if (old != null) {
            old.cancel(false);
        }
    }

    private boolean cancelPendingOff(int id) {
        boolean existed = false;
        ScheduledFuture<?> test = pendingOff.get(id);
        if (test != null) {
            log.info("Pending off existed for room: " + id);
            existed = true;
        }
        ScheduledFuture<?> old = pendingOff.getAndSet(id, null);
        if (old != null) {
            old.cancel(false);
        }
        return existed;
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
        String name = "light change";
        if (from) name = "presence change";
        if (auto[id]) {
            String reason = "";
            int[] darkBelowON = {3, 0, 100, 8, 100};
            int[] darkBelowOFF = {0, 0, 100, 1, 100};
            boolean dark = false;
            boolean isLightOn = lights.isLightOn(ROOM_LIGHTS[id][0]);
            if (isLightOn) {
                if (lightIntensity[id] <= darkBelowON[id]) dark = true;
            } else {
                if (lightIntensity[id] <= darkBelowOFF[id]) dark = true;
            }
            log.info("autoChangeLight id: {}, occupied: {}, dark: {}, isLightOn: {}", id, roomOccupancy[id], dark, isLightOn);

            if (from) {
                if (roomOccupancy[id]) {
                    log.info("presence changed in: {} to true", id);
                } else {
                    log.info("presence changed in: {} to false", id);
                }
            }
            switch (id) {

                /*
                и да ги сравнявам вместо кейсове
                ако фром е тру мога да взема присъствие
                ако фром е фолс мога да взема само светлината
                защо? всичко е глобално и ъпдейтнато
                 */
                case 2: //bathroom
                    //if all lights are off, turn only led strip at min brightness
                    //if (scene = night)
                    //bathroomLEDstrip.controlStrip(10,2);
                    //else
                    if (roomOccupancy[id] && !isLightOn)
                        onOccupancy(id, true, "occupied and bulb off. trigger from: " + name);
                    else if (isLightOn)
                        onOccupancy(id, false, "not occupied and bulb on. trigger from: " + name);
                    break;
                /*
                case 0: //livingroom
                    break;
                case 1: //bedroom
                    //за тук ще ми трябват и гейтовете за да знам дали е в леглото или на вратата
                    break;

                case 3: //kitchen
                    //с гейтовете мога да ползвам същия и за трапезарията
                    break;
                case 4: //hallway
                    break;

                 */
                default:
                    if (roomOccupancy[id] && dark && !isLightOn) {
                        reason = "TRUE; occupied, dark and bulb off. trigger from: " + name + ", light: " + lightIntensity[id] + " (dark: " + dark + ", roomOccupancy: " + roomOccupancy[id] + ")";
                        onOccupancy(id, true, reason);
                    }
                    else if (isLightOn) {
                        if (!dark && !roomOccupancy[id]){
                            reason = "FALSE; not occupied, not dark and bulb on. trigger from: " + name + ", light: " + lightIntensity[id] + " (dark: " + dark + ", roomOccupancy: " + roomOccupancy[id] + ")";
                        }else if (!dark && roomOccupancy[id]){
                            reason = "FALSE; not dark, occupied and bulb on. trigger from: " + name + ", light: " + lightIntensity[id] + " (dark: " + dark + ", roomOccupancy: " + roomOccupancy[id] + ")";
                        }else if (dark && !roomOccupancy[id]){
                            reason = "FALSE; not occupied, dark and bulb on. trigger from: " + name + ", light: " + lightIntensity[id] + " (dark: " + dark + ", roomOccupancy: " + roomOccupancy[id] + ")";
                        }else break;
                        onOccupancy(id, false, reason);
                    }
                    break;
            }
        }
    }
}