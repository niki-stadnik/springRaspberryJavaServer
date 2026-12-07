package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.presence;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/presence")
@RequiredArgsConstructor
@Slf4j
public class PresenceController {

    private final PresenceService service;

    @GetMapping("/variables")
    public ResponseEntity<Map<String, Object>> getMonitoringStatus(){
        return service.presenceVariables();
    }
}
