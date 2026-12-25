package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSensor;

import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.SmartDevice;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSwitch.LightStatusChangedEvent;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class LightSensorService extends SmartDevice<LightSensorModel, LightSensorModel> {

    @Getter
    @Accessors(fluent = true)
    private int lightSensorValue = 9999;
    private int lightSensorValueOld = 9999;

    private boolean sent = false;

    @Override
    protected String provideName() {
        return "lightSensor";
    }

    @Override
    protected String pairedWithName() {
        return "lightSensor";
    }

    @Override
    protected Class<LightSensorModel> provideDeviceModel() {
        return LightSensorModel.class;
    }

    @Override
    protected Class<LightSensorModel> provideClientModel() {
        return LightSensorModel.class;
    }

    @Override
    protected void loadVariables() {

    }

    @Override
    protected void handleDeviceData(LightSensorModel data) {
        //log.info("Received light sensor data: {}", data.toString());
        lightSensorValue = (int) data.lightValue();
        report("lux_outside", (int) data.lightValue());
        messaging.convertAndSend("/topic/client/" + deviceName, data);
        log.info("Recorded light sensor data: {}", lightSensorValue);
        if (lightSensorValueOld + 20 < lightSensorValue || lightSensorValueOld - 20 > lightSensorValue){
            lightSensorValueOld = lightSensorValue;
            eventPublisher.publishEvent(new LightSensorEvent(this, lightSensorValue));
        }
        //send on threshold breach
        /*
        if (!sent && lightSensorValue > 50) {
            sent = true;
            eventPublisher.publishEvent(new LightSensorEvent(this, lightSensorValue));
        }else if (sent && lightSensorValue <= 50){
            sent = false;
            eventPublisher.publishEvent(new LightSensorEvent(this, lightSensorValue));
        }
         */
    }

    @Override
    protected void handleClientData(LightSensorModel data) {

    }
}
