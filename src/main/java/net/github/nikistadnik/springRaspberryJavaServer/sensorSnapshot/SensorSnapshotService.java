package net.github.nikistadnik.springRaspberryJavaServer.sensorSnapshot;

import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.service.DeviceService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class SensorSnapshotService {
    private final List<DeviceService> sources;
    private final SensorSnapshotRepository repo;

    public SensorSnapshotService(List<DeviceService> sources, SensorSnapshotRepository repo) {
        this.sources = sources;
        this.repo = repo;
    }

    @Scheduled(cron = "0 * * * * *")
    void writeSnapshot() {
        Map<String, Double> all = new HashMap<>();
        sources.forEach(s -> all.putAll(s.currentReadings()));
        if (all.isEmpty()) return;
        repo.save(SensorSnapshot.from(all));
    }
}
