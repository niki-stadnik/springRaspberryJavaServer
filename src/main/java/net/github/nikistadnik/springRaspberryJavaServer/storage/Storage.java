package net.github.nikistadnik.springRaspberryJavaServer.storage;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.Accessors;

@NoArgsConstructor
@Accessors(fluent = true, chain = true)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
@Data
@Entity(name = "Storage")
@Table(name = "sensor_snapshot")
public class Storage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    //from bathroom fan
    @Column(name = "bath_temp_shaft")
    private Double bathTemp1;
    @Column(name = "bath_temp")
    private Double bathTemp2;
    @Column(name = "bath_hum_shaft")
    private Double bathHum1;
    @Column(name = "bath_hum")
    private Double bathHum2;

}