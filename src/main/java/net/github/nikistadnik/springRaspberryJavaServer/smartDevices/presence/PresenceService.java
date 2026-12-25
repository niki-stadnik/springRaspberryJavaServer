package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence;

import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.SmartDevice;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;

@Slf4j
@Service
public class PresenceService extends SmartDevice<PresenceModel, PresenceFromClientModel> {

    private final boolean[] motionDetected = {false, false, false, false, false, false, false};
    private final boolean[] stationaryDetected = {false, false, false, false, false};
    @Getter
    @Accessors(fluent = true)
    private final boolean[] roomOccupancy = {false, false, false, false, false};
    private final boolean[] roomOccupancyOld = {false, false, false, false, false};
    private final int[] roomOccupancyOffCounterM = {0, 0, 0, 0, 0};
    private final int[] roomOccupancyOffCounterS = {0, 0, 0, 0, 0};
    private final int[] roomOccupancyOffCount = {2, 2, 2, 2, 2};
    @Getter
    @Accessors(fluent = true)
    private final int[] lightIntensity = {0, 0, 0, 0, 0};
    private final int lightChange = 1;

    private final String[] dbColummnNames = {"lux_livingroom", "lux_bedroom", "", "lux_kitchen", "lux_hallway"};
    private final String[] dbDeviceNames = {"occupancy_livingroom", "occupancy_bedroom", "occupancy_bathroom", "occupancy_kitchen", "occupancy_hallway"};

    private Instant gracePeriod;

    PresenceClientModel configLivingroom = new PresenceClientModel("presence-livingroom", 35, 23, 10, 10, 10, 10, 10, 10, 10, 6, 6, 6, 6, 6, 6, 6, 6, 6);
    PresenceClientModel configBedroom = new PresenceClientModel("presence-bedroom", 35, 23, 10, 10, 10, 10, 10, 10, 10, 6, 6, 6, 6, 6, 6, 6, 6, 6);
    PresenceClientModel configBathroom = new PresenceClientModel("presence-bathroom", 35, 23, 10, 10, 10, 10, 10, 10, 10, 6, 6, 6, 6, 6, 6, 6, 6, 6);
    PresenceClientModel configKitchen = new PresenceClientModel("presence-kitchen", 35, 23, 10, 10, 10, 10, 10, 10, 10, 6, 6, 6, 6, 6, 6, 6, 6, 6);
    PresenceClientModel configHallway = new PresenceClientModel("presence-hallway", 35, 23, 10, 10, 10, 10, 10, 10, 10, 6, 6, 6, 6, 6, 6, 6, 6, 6);
    int[] defaultValues = {35, 23, 10, 10, 10, 10, 10, 10, 10, 1, 1, 15, 12, 12, 12, 12, 12, 12};

    @Override
    protected String provideName() {
        return "presence";
    }

    @Override
    protected String pairedWithName() {
        return "presence";
    }

    @Override
    protected Class<PresenceModel> provideDeviceModel() {
        return PresenceModel.class;
    }

    @Override
    protected Class<PresenceFromClientModel> provideClientModel() {
        return PresenceFromClientModel.class;
    }


    @Override
    protected void loadVariables() {
        fillModel(configLivingroom, appVariablesService.getIntArray("presence.config.livingroom", defaultValues));
        fillModel(configBedroom, appVariablesService.getIntArray("presence.config.bedroom", defaultValues));
        fillModel(configBathroom, appVariablesService.getIntArray("presence.config.bathroom", defaultValues));
        fillModel(configKitchen, appVariablesService.getIntArray("presence.config.kitchen", defaultValues));
        fillModel(configHallway, appVariablesService.getIntArray("presence.config.hallway", defaultValues));
    }

    private void fillModel(PresenceClientModel model, int[] data) {
        model.m0(data[0]);
        model.m1(data[1]);
        model.m2(data[2]);
        model.m3(data[3]);
        model.m4(data[4]);
        model.m5(data[5]);
        model.m6(data[6]);
        model.m7(data[7]);
        model.m8(data[8]);
        model.s0(data[9]);
        model.s1(data[10]);
        model.s2(data[11]);
        model.s3(data[12]);
        model.s4(data[13]);
        model.s5(data[14]);
        model.s6(data[15]);
        model.s7(data[16]);
        model.s8(data[17]);
    }

    @Override
    protected void handleDeviceData(PresenceModel data) {
        //log.info(data.toString());
        int id = data.id();
        if (data.requestConfig()) {
            sendConfig(id);
            return;
        }
        if (data.stationaryGateEnergy() != null) {
            if (data.motionDetected() != motionDetected[id]) {
                motionDetected[id] = data.motionDetected();
                if (motionDetected[id]) {
                    log.info("In: " + id + " Motion detected! - " + data);
                    roomOccupancy[id] = true;
                    roomOccupancyOffCounterM[id] = 0;
                } else {
                    log.info("In: " + id + " Motion not detected! - " + data);
                }
            }
            if (data.stationaryDetected() != stationaryDetected[id]) {
                stationaryDetected[id] = data.stationaryDetected();
                if (stationaryDetected[id]) {
                    log.info("In: " + id + " Stationary detected! - " + data);
                    roomOccupancyOffCounterS[id] = 0;
                    if (gracePeriod == null || Duration.between(gracePeriod, Instant.now()).toSeconds() <= 5) {
                    //if (gracePeriod == null || Duration.between(gracePeriod, Instant.now()).toMinutes() >= 5) {
                        roomOccupancy[id] = true;   //stationary can make occupancy true only in the gracePeriod of 5 minutes after the occupancy was true
                    }
                } else {
                    log.info("In: " + id + " Stationary not detected! - " + data);
                }
            }
            if (id != 2) report(dbColummnNames[id], data.lightSensor());
            if (data.lightSensor() != lightIntensity[id]) {
                if (data.lightSensor() > lightIntensity[id] + lightChange || data.lightSensor() < lightIntensity[id] - lightChange) {
                    log.info("In: " + id + " Light intensity detected! - " + data);
                    eventPublisher.publishEvent(new LightChangeEvent(id, roomOccupancy, motionDetected, stationaryDetected, lightIntensity));
                }
                lightIntensity[id] = data.lightSensor();
            }
            if (roomOccupancy[id]){
                if (!motionDetected[id] && roomOccupancyOffCounterM[id] <= roomOccupancyOffCount[id]){
                    roomOccupancyOffCounterM[id]++;
                }
                if (!stationaryDetected[id] && roomOccupancyOffCounterS[id] <= roomOccupancyOffCount[id]){
                    roomOccupancyOffCounterS[id]++;
                }
                if (roomOccupancyOffCounterM[id] >= roomOccupancyOffCount[id] && roomOccupancyOffCounterS[id] >= roomOccupancyOffCount[id]){
                    roomOccupancyOffCounterM[id] = 0;
                    roomOccupancyOffCounterS[id] = 0;
                    gracePeriod = Instant.now();
                    roomOccupancy[id] = false;
                    //eventLog.stateChange(dbDeviceNames[id], "occupancy", "false", "sensor", Instant.now(), Map.of("stationary_gates", Arrays.toString(data.stationaryGateEnergy()), "motion_gates", Arrays.toString(data.movingGateEnergy())));
                }
            }
            if (roomOccupancy[id] != roomOccupancyOld[id]){
                eventPublisher.publishEvent(new PresenceChangedEvent(id, roomOccupancy, motionDetected, stationaryDetected, lightIntensity));
                roomOccupancyOld[id] = roomOccupancy[id];
                eventLog.stateChange(dbDeviceNames[id], "occupancy", String.valueOf(roomOccupancy[id]), "sensor", Instant.now(), Map.of("stationary_gates", Arrays.toString(data.stationaryGateEnergy()), "motion_gates", Arrays.toString(data.movingGateEnergy()), "light_intensity", data.lightSensor()));
            }
        }
        data.roomOccupancy(roomOccupancy);
        messaging.convertAndSend("/topic/client/" + deviceName, data);
    }

    @Override
    protected void handleClientData(PresenceFromClientModel data) {
        switch (data.id()){
            case 0:
                if (compareVariables(configLivingroom, data)) {
                    PresenceClientModel old = configLivingroom;
                    fillModel(configLivingroom, data.values());
                    eventLog.settingsChange("webUI", "presence.config.livingroom", null, null, Map.of("oldValue", old, "newValue", configLivingroom));
                    appVariablesService.setIntArray("presence.config.livingroom", data.values());
                    messaging.convertAndSend("/topic/presence", configLivingroom);
                }
                break;
            case 1:
                if (compareVariables(configBedroom, data)) {
                    PresenceClientModel old = configBedroom;
                    fillModel(configBedroom, data.values());
                    eventLog.settingsChange("webUI", "presence.config.livingroom", null, null, Map.of("oldValue", old, "newValue", configBedroom));
                    appVariablesService.setIntArray("presence.config.bedroom", data.values());
                    messaging.convertAndSend("/topic/presence", configBedroom);
                }
                break;
            case 2:
                if (compareVariables(configBathroom, data)) {
                    PresenceClientModel old = configBathroom;
                    fillModel(configBathroom, data.values());
                    eventLog.settingsChange("webUI", "presence.config.livingroom", null, null, Map.of("oldValue", old, "newValue", configBathroom));
                    appVariablesService.setIntArray("presence.config.bathroom", data.values());
                    messaging.convertAndSend("/topic/presence", configBathroom);
                }
                break;
            case 3:
                if (compareVariables(configKitchen, data)) {
                    PresenceClientModel old = configKitchen;
                    fillModel(configKitchen, data.values());
                    eventLog.settingsChange("webUI", "presence.config.livingroom", null, null, Map.of("oldValue", old, "newValue", configKitchen));
                    appVariablesService.setIntArray("presence.config.kitchen", data.values());
                    messaging.convertAndSend("/topic/presence", configKitchen);
                }
                break;
            case 4:
                if (compareVariables(configHallway, data)) {
                    PresenceClientModel old = configHallway;
                    fillModel(configHallway, data.values());
                    eventLog.settingsChange("webUI", "presence.config.livingroom", null, null, Map.of("oldValue", old, "newValue", configHallway));
                    appVariablesService.setIntArray("presence.config.hallway", data.values());
                    messaging.convertAndSend("/topic/presence", configHallway);
                }
                break;
        }
    }

    private boolean compareVariables(PresenceClientModel model, PresenceFromClientModel data) {
        if     (model.m0() != data.values()[0] ||
                model.m1() != data.values()[1] ||
                model.m2() != data.values()[2] ||
                model.m3() != data.values()[3] ||
                model.m4() != data.values()[4] ||
                model.m5() != data.values()[5] ||
                model.m6() != data.values()[6] ||
                model.m7() != data.values()[7] ||
                model.m8() != data.values()[8] ||
                model.s0() != data.values()[9] ||
                model.s1() != data.values()[10] ||
                model.s2() != data.values()[11] ||
                model.s3() != data.values()[12] ||
                model.s4() != data.values()[13] ||
                model.s5() != data.values()[14] ||
                model.s6() != data.values()[15] ||
                model.s7() != data.values()[16] ||
                model.s8() != data.values()[17]
        ) return true;
        return false;
    }

    private void sendConfig(int id) {
        switch(id){
            case 0:
                messaging.convertAndSend("/topic/presence", configLivingroom);
                break;
            case 1:
                messaging.convertAndSend("/topic/presence", configBedroom);
                break;
            case 2:
                messaging.convertAndSend("/topic/presence", configBathroom);
                break;
            case 3:
                messaging.convertAndSend("/topic/presence", configKitchen);
                break;
            case 4:
                messaging.convertAndSend("/topic/presence", configHallway);
                break;
        }
    }

    public ResponseEntity<Map<String, Object>> presenceVariables() {
        log.info("presence sent");
        Map<String, Object> response = Map.of(
                "configLivingroom", configLivingroom,
                "configBedroom", configBedroom,
                "configBathroom", configBathroom,
                "configKitchen", configKitchen,
                "configHallway", configHallway
        );
        return ResponseEntity.ok(response);
    }
}
