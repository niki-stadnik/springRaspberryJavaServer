package net.github.nikistadnik.springRaspberryJavaServer.service;

import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.bathroomLEDstrip.BathroomLEDstripService;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSensor.LightSensorEvent;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSensor.LightSensorService;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSwitch.LightSwitchService;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence.LightChangeEvent;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence.PresenceChangedEvent;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence.PresenceService;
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

    private final int ROOM_COUNT = 5;
    private final int[][] ROOM_LIGHTS = {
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
    private final ModeSelectorService modeService;
    private final LightSensorService lightSensorService;
    private final PresenceService presenceService;

    private final boolean[] auto = new boolean[ROOM_COUNT];

    private final AtomicReferenceArray<Duration> offDelay = new AtomicReferenceArray<>(ROOM_COUNT);
    private final AtomicReferenceArray<ScheduledFuture<?>> pendingOff = new AtomicReferenceArray<>(ROOM_COUNT);

    public AutoLightsService(TaskScheduler taskScheduler, LightSwitchService lights, BathroomLEDstripService bathroomLEDstrip, ModeSelectorService modeService, LightSensorService lightSensorService, PresenceService presenceService) {
        this.taskScheduler = taskScheduler;
        this.lights = lights;
        this.bathroomLEDstrip = bathroomLEDstrip;
        this.modeService = modeService;
        this.lightSensorService = lightSensorService;
        this.presenceService = presenceService;
        offDelay.set(0, Duration.ofMinutes(10));//livingroom
        offDelay.set(1, Duration.ofMinutes(10));//bedroom
        offDelay.set(2, Duration.ofSeconds(1));//bathroom
        offDelay.set(3, Duration.ofMinutes(1));//kitchen
        offDelay.set(4, Duration.ofMinutes(1));//hallway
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
    public void onOccupancy(int id, boolean state, StringBuilder reason) {
        log.info("onOccupancy id: {}, state: {}, reason: {}", id, state, reason.toString());
        if (id < 0 || id >= ROOM_COUNT) {
            log.warn("Occupancy event with invalid room {}", id);
            return;
        }
        if (state) {
            boolean existed = cancelPendingOff(id);      // someone is here: abort the timer
            if (existed) {
                reason.append(" (pending off canceled)");
                log.info("Pending off canceled!");
            }
            lights.setLight(ROOM_LIGHTS[id][0], true, "auto", reason); // and make sure the light is on
            //lights.setLights(ROOM_LIGHTS[id], true); // and make sure the light is on
        } else {
            scheduleOff(id, reason);           // room empty or lit: start the countdown
        }
    }

    private void scheduleOff(int id, StringBuilder reason) {
        ScheduledFuture<?> test = pendingOff.get(id);
        if (test != null && !test.isDone()) {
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
    private void handlePresenceChange(PresenceChangedEvent event) {
        testRoom(event.id());
        //autoChangeLight(true, event.id(), event.roomOccupancy(), event.motionDetected(), event.stationaryDetected(), event.lightIntensity());
        log.info(Arrays.toString(event.roomOccupancy()));
    }
    @EventListener
    private void handleInsideLightChange(LightChangeEvent event) {
        testRoom(event.id());
        //autoChangeLight(false, event.id(), event.roomOccupancy(), event.motionDetected(), event.stationaryDetected(), event.lightIntensity());
    }

    @EventListener
    private void handleOutsideLightChange(LightSensorEvent event) {
        for (int i = 0; i < 5; i++) {
            testRoom(i);
            /*
            if (auto[i]) {
                if (lightSensorService.lightSensorValue() > 50) {
                    if (i != 2 && i != 4 && lights.isLightOn(ROOM_LIGHTS[i][0])) {
                        log.info("no idea, bulb on, light outside, bulb on by auto - flag off");
                        String reason = "FALSE; no idea, not dark and bulb on. trigger from: outsideLight, roomOccupancy: " + presenceService.roomOccupancy()[i];
                        onOccupancy(i, false, reason);
                        //todo pull curtains away
                    }
                } else if (presenceService.roomOccupancy()[i]) {
                    log.info("dark outside, occupied - flag on");
                    String reason = "TRUE; occupied, dark and bulb off. trigger from: outsideLight, roomOccupancy: " + presenceService.roomOccupancy()[i];
                    onOccupancy(i, true, reason);
                }
            }

             */
        }
    }

    @EventListener
    private void handleModeChange(ModeChangeEvent event) {
        if (event.mode().equals("nightMode")) {
            for (int i = 0; i < 5; i++) {
                testRoom(i);
            }
        }
    }


    public void testRoom(int room) {
        if (auto[room]) {
            StringBuilder reason = new StringBuilder();
            Boolean occupancy = occupancyCheck(room, reason);
            if (occupancy == null) return;
            if (modeCheck(room, occupancy, reason)) return;
            log.info("all conditions met, toggle bulb");
            onOccupancy(room, occupancy, reason);
        }
    }

    private Boolean occupancyCheck(int room, StringBuilder reason) {
        if (presenceService.roomOccupancy()[room]) {
            reason.append("occupied");
            switch (room) {
                //case 0:   //livingroom
                //case 1:   //bedroom
                case 2:     //bathroom
                    return true;
                //case 3:   //kitchen
                case 4:     //hallway
                    //return insideLightCheck(room, reason);
                    return true;
                default:
                    return outsideLightCheck(room, reason);
            }
        } else {
            reason.append("UnOccupied");
            switch (room) {
                //case 0:   //livingroom
                //case 1:   //bedroom
                //case 2:   //bathroom
                //case 3:   //kitchen
                //case 4:   //hallway
                default:
                    return bulbPowerCheck(room, reason);
            }
        }
    }

    private Boolean outsideLightCheck(int room, StringBuilder reason) {
        if (lightSensorService.lightSensorValue() > 660) {
            reason.append(", light outside");
            if (lights.lastToggledBy()[room].equals("auto")) return bulbPowerCheck(room, reason);
            //todo pull curtains away
            return null;
        } else {
            reason.append(", dark outside");
            return true;
        }
    }

    private Boolean insideLightCheck(int room, StringBuilder reason) {
        if (presenceService.lightIntensity()[room] < 1) {
            reason.append(", low light inside");
            return true;
        }
        return null;
    }

    private Boolean bulbPowerCheck(int room, StringBuilder reason) {
        switch (room) {
            //case 0:   //livingroom
            //case 1:   //bedroom
            case 2:   //bathroom
                if (bathroomLEDstrip.duty() > 0) bathroomLEDstrip.controlStrip(0, 5);
                if (lights.isLightOn(ROOM_LIGHTS[room][0])) return false;
                else return null;
            //case 3:   //kitchen
            //case 4:   //hallway
            default:
                if (lights.isLightOn(ROOM_LIGHTS[room][0])) return false;
                else return null;
        }
    }

    private boolean modeCheck(int room, Boolean state, StringBuilder reason) {
        if (modeService.nightMode()) {
            reason.append(", night mode");
            switch (room) {
                //case 0:   //livingroom
                //case 1:   //bedroom
                case 2:   //bathroom
                    if (state) {
                        bathroomLEDstrip.controlStrip(10, 5);   //todo add from and reason, for logging
                    } else {
                        bathroomLEDstrip.controlStrip(0, 5);
                    }
                    break;
                //case 3:   //kitchen
                //case 4:   //hallway
                default:
                    lights.setLight(ROOM_LIGHTS[room][0], false, "auto", reason);
                    break;
            }
            return true;
        }else return false;
        //after other checks are done, see if modifiers are to be made before turning on or off if at all
    }

            //ако лампата е била пусната когато навън е било светло - да изключи ауто изключването
            //да предвидя различните ауто режими, макар че по един булеан за ауто он и ауто оф ще са ок

            //нощен режим
            //димирани лампи при окупация на всичко освен спалня
            //за спалня димирана лампа само при много силно движение

            //дали да го направя със сглобяваща се логиа?
            //всички проверки да са си като отделни методи и всяка стая да има масив със тригери, за да знае кои методи да вика

            //todo да взема в предвид спиране на офф таймери когато бъде засечено движение отново, дори когато лампата е светната, трябва да се прати сигнал за пускане

}