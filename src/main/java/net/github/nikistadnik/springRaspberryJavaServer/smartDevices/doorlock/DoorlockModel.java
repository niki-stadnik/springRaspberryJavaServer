package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.doorlock;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DoorlockModel {

    private int position;
    private boolean door;
    private String debug;

}
