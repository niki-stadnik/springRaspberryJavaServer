package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Accessors(fluent = true)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PresenceModel {
    /*
    private int dataType;
    private int targetState;
    private int movingDistance;
    private int movingEnergy;
    private int stationaryDistance;
    private int stationaryEnergy;
    private int detectionDistance;
    private int lightSensor;
     */
    private int lightSensor;
    private int[] movingGateEnergy;
    private int[] stationaryGateEnergy;
    private boolean motionDetected;
    private boolean stationaryDetected;
    private String tag;
    private int id;
    private boolean requestConfig;
    private boolean[] roomOccupancy = {false, false, false, false, false};
}
