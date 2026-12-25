package net.github.nikistadnik.springRaspberryJavaServer.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.model.ModesFromClientModel;
import net.github.nikistadnik.springRaspberryJavaServer.model.ModesToClientModel;
import net.github.nikistadnik.springRaspberryJavaServer.service.ModeSelectorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/modes")
@RequiredArgsConstructor
@Slf4j
public class ModesController {

    private final ModeSelectorService modeSelectorService;

    @PostMapping("/setMode")
    public ResponseEntity<ModesToClientModel> setMode(@RequestBody ModesFromClientModel request){
        log.info("Setting mode to: {}", request);
        if (request.mode() == null || request.mode().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        modeSelectorService.setMode(request);
        return ResponseEntity.ok(modeSelectorService.modesStatus());
    }

    @GetMapping("/status")
    public ResponseEntity<ModesToClientModel> getModesStatus(){
        return ResponseEntity.ok(modeSelectorService.modesStatus());
    }
}
