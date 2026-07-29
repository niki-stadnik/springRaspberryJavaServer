package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence;

import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.SmartDevice;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Slf4j
@Service
public class PresenceService extends SmartDevice<PresenceModel, PresenceModel> {

    private static final boolean[] motionDetected = { false, false, false, false, false ,false ,false};
    private static final boolean[] stationaryDetected = { false, false, false, false, false };
    private static final boolean[] roomOccupancy = { false, false, false, false, false };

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
    protected Class<PresenceModel> provideClientModel() {
        return PresenceModel.class;
    }

    @Override
    protected void loadVariables() {

    }

    @Override
    protected void handleDeviceData(PresenceModel data) {
        //log.info(data.toString());
        int id = data.id();
        if (data.stationaryGateEnergy() != null) {
            if (data.motionDetected() != motionDetected[id]) {
                motionDetected[id] = data.motionDetected();
                if (motionDetected[id]) {
                    log.info("Motion detected! - " + data);
                    roomOccupancy[id] = true;
                } else {
                    log.info("Motion not detected! - " + data);
                }
            }
            if (data.stationaryDetected() != stationaryDetected[id]) {
                stationaryDetected[id] = data.stationaryDetected();
                if (stationaryDetected[id]) {
                    log.info("Stationary detected! - " + data);
                    roomOccupancy[id] = true;
                } else {
                    log.info("Stationary not detected! - " + data);
                }
            }
        }
    }

    @Override
    protected void handleClientData(PresenceModel data) {

    }
}
