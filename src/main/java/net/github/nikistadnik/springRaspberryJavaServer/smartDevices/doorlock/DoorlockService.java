package net.github.nikistadnik.springRaspberryJavaServer.smartDevices.doorlock;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.service.DeviceService;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.SmartDevice;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.doorman.DoormanDoorButtonEvent;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.doorman.DoormanDoorRfidEvent;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.herbPot.HerbPotFromClientModel;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.herbPot.HerbPotModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

@Service
@Slf4j
public class DoorlockService extends SmartDevice<DoorlockModel, DoorlockClientModel> {

    private static int position = 0;
    private static boolean door = false;

    private CompletableFuture<Boolean> statusDoorFuture = new CompletableFuture<>();

    DoorlockClientModel unlock = new DoorlockClientModel(11762, 30000, 1000, 15000, 2960, 3010, 6120, 6170, 9210, 9260);
    DoorlockClientModel lock = new DoorlockClientModel(2162, 30000, 1000, 15000, 3950, 4000, 7150, 7200, 10350, 10400);



    @Scheduled(fixedRate = 1000)
    synchronized void lockUpdate() {
        messaging.convertAndSend("/topic/clientDoorlock", new DoorlockModel(position, door, ""));
    }

    @EventListener
    public void rfidMonitor(DoormanDoorRfidEvent event) {
        unlockAndLockAfter();
    }


    @EventListener
    @Async
    public void moveDoorLock(DoormanDoorButtonEvent event) {
        if (event.held() > 25)
            unlockAndLockAfter();
    }

    public void unlockAndLockAfter() {
        moveLock(false);
        try {
            boolean result = statusDoorFuture.orTimeout(60000, java.util.concurrent.TimeUnit.MILLISECONDS).get();
            System.out.println("Variable changed to: " + result);
        } catch (Exception e) {
            // Triggers if 30 seconds pass without complete() being called
            System.out.println("Timed out waiting for variable change after 30 seconds.");
        }finally {
            // Reset the future for the next run if necessary
            statusDoorFuture = new CompletableFuture<>();
        }
        while (!door) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        while (door) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        if (!door && position > 3000){
            moveLock(true);
        }
        //todo trigger a method, that checks if anyone is left home, and turn off lights and so on if not.
    }


    public void moveLock(boolean move){
        if (move)
            messaging.convertAndSend("/topic/doorlock", lock);
        else
            messaging.convertAndSend("/topic/doorlock", unlock);

    }

    @Override
    protected String provideName() {
        return "doorlock";
    }

    @Override
    protected String pairedWithName() {
        return "doorlock";
    }

    @Override
    protected Class<DoorlockModel> provideDeviceModel() {
        return DoorlockModel.class;
    }

    @Override
    protected Class<DoorlockClientModel> provideClientModel() {
        return DoorlockClientModel.class;
    }

    @Override
    protected void loadVariables() {
        lock.move(appVariablesService.getInt("doorlock.lock.move", 2162));
        lock.acc(appVariablesService.getInt("doorlock.lock.acc", 30000));
        lock.minSpeed(appVariablesService.getInt("doorlock.lock.minSpeed", 1000));
        lock.maxSpeed(appVariablesService.getInt("doorlock.lock.maxSpeed", 15000));
        lock.i11(appVariablesService.getInt("doorlock.lock.position.11", 3950));
        lock.i12(appVariablesService.getInt("doorlock.lock.position.12", 4000));
        lock.i21(appVariablesService.getInt("doorlock.lock.position.21", 7150));
        lock.i22(appVariablesService.getInt("doorlock.lock.position.22", 7200));
        lock.i31(appVariablesService.getInt("doorlock.lock.position.31", 10350));
        lock.i32(appVariablesService.getInt("doorlock.lock.position.32", 10400));

        unlock.move(appVariablesService.getInt("doorlock.unlock.move", 11762));
        unlock.acc(appVariablesService.getInt("doorlock.unlock.acc", 30000));
        unlock.minSpeed(appVariablesService.getInt("doorlock.unlock.minSpeed", 1000));
        unlock.maxSpeed(appVariablesService.getInt("doorlock.unlock.maxSpeed", 15000));
        unlock.i11(appVariablesService.getInt("doorlock.unlock.position.11", 2960));
        unlock.i12(appVariablesService.getInt("doorlock.unlock.position.12", 3010));
        unlock.i21(appVariablesService.getInt("doorlock.unlock.position.21", 6120));
        unlock.i22(appVariablesService.getInt("doorlock.unlock.position.22", 6170));
        unlock.i31(appVariablesService.getInt("doorlock.unlock.position.31", 9210));
        unlock.i32(appVariablesService.getInt("doorlock.unlock.position.32", 9260));
    }

    private int spam = 0;
    @Override
    protected void handleDeviceData(DoorlockModel data) {
        if (spam == 10) {
            log.info("DoorlockModel: " + data);
            spam = 0;
        }
        spam++;
        position = data.getPosition();
        report("door_lock_pos", position);
        door = data.isDoor();
        statusDoorFuture.complete(door);
        lockUpdate();
    }

    @Override
    protected void handleClientData(DoorlockClientModel data) {
        if (data.move() < 5000){
            if (lock.move() != data.move()) appVariablesService.setInt("doorlock.lock.move", data.move());
            if (lock.acc() != data.acc()) appVariablesService.setInt("doorlock.lock.acc", data.acc());
            if (lock.minSpeed() != data.minSpeed()) appVariablesService.setInt("doorlock.lock.minSpeed", data.minSpeed());
            if (lock.maxSpeed() != data.maxSpeed()) appVariablesService.setInt("doorlock.lock.maxSpeed", data.maxSpeed());
            if (lock.i11() != data.i11()) appVariablesService.setInt("doorlock.lock.position.11", data.i11());
            if (lock.i12() != data.i12()) appVariablesService.setInt("doorlock.lock.position.12", data.i12());
            if (lock.i21() != data.i21()) appVariablesService.setInt("doorlock.lock.position.21", data.i21());
            if (lock.i22() != data.i22()) appVariablesService.setInt("doorlock.lock.position.22", data.i22());
            if (lock.i31() != data.i31()) appVariablesService.setInt("doorlock.lock.position.31", data.i31());
            if (lock.i32() != data.i32()) appVariablesService.setInt("doorlock.lock.position.32", data.i32());
        }else{
            if (unlock.move() != data.move()) appVariablesService.setInt("doorlock.unlock.move", data.move());
            if (unlock.acc() != data.acc()) appVariablesService.setInt("doorlock.unlock.acc", data.acc());
            if (unlock.minSpeed() != data.minSpeed()) appVariablesService.setInt("doorlock.unlock.minSpeed", data.minSpeed());
            if (unlock.maxSpeed() != data.maxSpeed()) appVariablesService.setInt("doorlock.unlock.maxSpeed", data.maxSpeed());
            if (unlock.i11() != data.i11()) appVariablesService.setInt("doorlock.unlock.position.11", data.i11());
            if (unlock.i12() != data.i12()) appVariablesService.setInt("doorlock.unlock.position.12", data.i12());
            if (unlock.i21() != data.i21()) appVariablesService.setInt("doorlock.unlock.position.21", data.i21());
            if (unlock.i22() != data.i22()) appVariablesService.setInt("doorlock.unlock.position.22", data.i22());
            if (unlock.i31() != data.i31()) appVariablesService.setInt("doorlock.unlock.position.31", data.i31());
            if (unlock.i32() != data.i32()) appVariablesService.setInt("doorlock.unlock.position.32", data.i32());
        }
        loadVariables();
        messaging.convertAndSend("/topic/doorlock", data);
    }


    public ResponseEntity<Map<String, Object>> lockPositions() {
        log.info("lockPositions sent");
        Map<String, Object> response = Map.of(
                "lock", lock,
                "unlock", unlock
        );
        return ResponseEntity.ok(response);
    }
}
