package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSwitch;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LightSwitchModel {

    private boolean light0;
    private boolean light1;
    private boolean light2;
    private boolean light3;
    private boolean light4;
    private boolean light5;
    private boolean light6;
    private int samples;
    private String debug;

}
