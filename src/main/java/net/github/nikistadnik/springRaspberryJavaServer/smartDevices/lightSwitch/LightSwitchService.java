package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.lightSwitch;

import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.SmartDevice;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReferenceArray;

@Slf4j
@Service
public class LightSwitchService extends SmartDevice<LightSwitchModel, LightSwitchClientModel> {

    private boolean flag = false;
    private boolean disregard = false;

    @Getter
    @Accessors(fluent = true)
    private final String[] lastToggledBy = {"", "", "", "", "", "", ""};

    private final AtomicReferenceArray<Boolean> light = new AtomicReferenceArray<>(7);

    private final AtomicReferenceArray<Boolean> desired = new AtomicReferenceArray<>(7);

    private record PendingChange(String source, boolean target, long expiresAt, String reason, Instant askedForAt) {}
    private final AtomicReferenceArray<PendingChange> pendingChangeArray = new AtomicReferenceArray<>(7);

    private final String[] dbDeviceNames = {"light_bedroom", "light_bathroom", "light_kitchen", "light_diningroom", "light_livingroom", "light_balcony", "light_hallway"};

    @Override
    protected String provideName() {
        return "lightSwitch";
    }

    @Override
    protected String pairedWithName() {
        return "doorman";
    }

    @Override
    protected Class provideDeviceModel() {
        return LightSwitchModel.class;
    }

    @Override
    protected Class provideClientModel() {
        return LightSwitchClientModel.class;
    }

    @Override
    protected void loadVariables() {
        for (int i = 0; i < light.length(); i++) {
            light.set(i, Boolean.FALSE);
        }
    }

    public boolean isLightOn(int index) {
        return Boolean.TRUE.equals(light.get(index));
    }

    @Override
    protected void handleDeviceData(LightSwitchModel data) {
        messaging.convertAndSend("/topic/lightsClient", data);
        boolean[] newLight = new boolean[7];
        //log.info(data.toString());
        newLight[0] = data.isLight0();  //Спалня
        newLight[1] = data.isLight1();  //Баня
        newLight[2] = data.isLight2();  //Кухня
        newLight[3] = data.isLight3();  //Трапезария
        newLight[4] = data.isLight4();  //Хол
        newLight[5] = data.isLight5();  //Балкон
        newLight[6] = data.isLight6();  //Коридор
        //check for updated state
        for (int i = 0; i < 7; i++) {
            if (!Objects.equals(newLight[i], light.get(i))) {
            //if (deviceRegistry.lightSwitchState().light()[i].get() != newLight[i]) {
                light.set(i, newLight[i]);
                deviceRegistry.lightSwitchState().light()[i].set(newLight[i]);
                log.info(data.toString());
                log.info("light change: {} -> {}", i, newLight[i]);
                if (pendingChangeArray.get(i) != null && pendingChangeArray.get(i).expiresAt > System.currentTimeMillis()) {
                    lastToggledBy[i] = pendingChangeArray.get(i).source;
                    eventPublisher.publishEvent(new LightStatusChangedEvent(this, i, newLight[i], pendingChangeArray.get(i).source));
                    eventLog.stateChange(dbDeviceNames[i], "power", String.valueOf(newLight[i]), pendingChangeArray.get(i).source, Instant.now(), Map.of("reason", pendingChangeArray.get(i).reason, "askedForAt", pendingChangeArray.get(i).askedForAt.toString()));
                }else{
                    lastToggledBy[i] = "manual";
                    eventPublisher.publishEvent(new LightStatusChangedEvent(this, i, newLight[i], "manual"));
                    eventLog.stateChange(dbDeviceNames[i], "power", String.valueOf(newLight[i]), "manual");
                }
            }
        }
        if (!flag) {
            if (!disregard) {
                flag = true;
            } else disregard = false;
        }
    }

    @Override
    protected void handleClientData(LightSwitchClientModel data) {
        String source = "webUI";
        log.info(data.toString());
        applyLightState(data.switchStateOf(), data.stateLight(), source, "");
    }
    private void applyLightState(boolean[] switchStateOf, boolean[] newLight, String source, String reason) {
        long start = System.currentTimeMillis();
        long expiresAt = start + 5000;
        CompletableFuture.runAsync(() -> {
            boolean flagLoop = true;
            while (flagLoop) {
                flagLoop = false;
                for (int i = 0; i < 7; i++) {
                    if (switchStateOf[i]) {
                        //if (newLight[i] == deviceRegistry.lightSwitchState().light()[i].get()) {
                        if (Objects.equals(newLight[i], light.get(i))) {
                            switchStateOf[i] = false;
                        } else {
                            flagLoop = true;
                            pendingChangeArray.set(i, new PendingChange(source, true, expiresAt, reason, Instant.now()));
                        }
                    }
                }
                if (flagLoop) {
                    if (flag) {
                        flag = false;
                        disregard = true;
                        log.info("change state of: {}", Arrays.toString(switchStateOf));
                        messaging.convertAndSend("/topic/lightSwitch", new LightSwitchCommandModel(switchStateOf[0], switchStateOf[1], switchStateOf[2], switchStateOf[3], switchStateOf[4], switchStateOf[5], switchStateOf[6], newLight[0], newLight[1], newLight[2], newLight[3], newLight[4], newLight[5], newLight[6]));
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                    }
                }
                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                if (System.currentTimeMillis() - start > 5000) {
                    flagLoop = false;
                    log.info("light command timeout");
                    for (int i = 0; i < 7; i++) {
                        if (!Objects.equals(newLight[i], light.get(i))) {
                            eventLog.stateChangeFail(dbDeviceNames[i], "power", String.valueOf(light.get(i)), pendingChangeArray.get(i).source, Instant.now(), Map.of("reason", pendingChangeArray.get(i).reason, "askedForAt", pendingChangeArray.get(i).askedForAt.toString()));
                        }
                    }
                }
            }
        });
    }
    public void setLight(int id, boolean state, String source, StringBuilder reasonB) {
        log.info("setLight: " + id + " " + state);
        boolean[] command = new boolean[7]; // which lights to change
        boolean[] target = new boolean[7];  // what state they should end up in
        command[id] = true;
        target[id] = state;
        String reason = reasonB.toString();
        applyLightState(command, target, source, reason);
    }
    public void setLights(int[] ids, boolean state, String source, StringBuilder reasonB) {
        boolean[] command = new boolean[7];
        boolean[] target = new boolean[7];
        for (int id : ids) {
            command[id] = true;
            target[id] = state;
        }
        String reason = reasonB.toString();
        applyLightState(command, target, source, reason);
    }
}
//todo да се направи контрол над ауто от уи. да логвам направени промени по настройките
