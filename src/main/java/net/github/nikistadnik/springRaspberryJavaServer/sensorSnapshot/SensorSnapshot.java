package net.github.nikistadnik.springRaspberryJavaServer.sensorSnapshot;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "sensor_snapshot")
public class SensorSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "bath_temp")        private Double bathTemp;
    @Column(name = "bath_hum")         private Double bathHum;
    @Column(name = "bath_temp_shaft")  private Double bathTempShaft;
    @Column(name = "bath_hum_shaft")   private Double bathHumShaft;
    @Column(name = "door_lock_pos")    private Double doorLockPos;
    @Column(name = "herb_1_temp")      private Double herb1Temp;
    @Column(name = "herb_1_hum")       private Double herb1Hum;
    @Column(name = "herb_2_temp")      private Double herb2Temp;
    @Column(name = "herb_2_hum")       private Double herb2Hum;
    @Column(name = "lux_livingroom")   private Double luxLivingroom;
    @Column(name = "lux_bedroom")      private Double luxBedroom;
    @Column(name = "lux_kitchen")      private Double luxKitchen;
    @Column(name = "lux_hallway")      private Double luxHallway;
    @Column(name = "lux_outside")      private Double luxOutside;

    protected SensorSnapshot() {}      // required by JPA

    public static SensorSnapshot from(Map<String, Double> values) {
        SensorSnapshot s = new SensorSnapshot();
        s.recordedAt = Instant.now();
        values.forEach((column, v) -> {
            switch (column) {
                case "bath_temp"       -> s.bathTemp = v;
                case "bath_hum"        -> s.bathHum = v;
                case "bath_temp_shaft" -> s.bathTempShaft = v;
                case "bath_hum_shaft"  -> s.bathHumShaft = v;
                case "door_lock_pos"   -> s.doorLockPos = v;
                case "herb_1_temp"     -> s.herb1Temp = v;
                case "herb_1_hum"      -> s.herb1Hum = v;
                case "herb_2_temp"     -> s.herb2Temp = v;
                case "herb_2_hum"      -> s.herb2Hum = v;
                case "lux_livingroom"  -> s.luxLivingroom = v;
                case "lux_bedroom"     -> s.luxBedroom = v;
                case "lux_kitchen"     -> s.luxKitchen = v;
                case "lux_hallway"     -> s.luxHallway = v;
                case "lux_outside"     -> s.luxOutside = v;
                default -> throw new IllegalArgumentException("Unknown sensor column: " + column);
            }
        });
        return s;
    }
}
