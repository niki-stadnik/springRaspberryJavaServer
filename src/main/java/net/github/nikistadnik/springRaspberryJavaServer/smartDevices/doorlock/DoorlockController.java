package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.doorlock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/doorlock")
@RequiredArgsConstructor
@Slf4j
public class DoorlockController {

    private final DoorlockService service;

    @GetMapping("/variables")
    public ResponseEntity<Map<String, Object>> getMonitoringStatus(){
        return service.lockPositions();
    }

}

