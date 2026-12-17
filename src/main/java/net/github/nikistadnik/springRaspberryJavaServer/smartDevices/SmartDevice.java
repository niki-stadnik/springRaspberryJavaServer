package net.github.nikistadnik.springRaspberryJavaServer.smartDevices;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.discord.DiscordServiceBE;
import net.github.nikistadnik.springRaspberryJavaServer.eventLog.EventLogService;
import net.github.nikistadnik.springRaspberryJavaServer.offlineVariables.AppVariablesService;
import net.github.nikistadnik.springRaspberryJavaServer.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.env.Environment;
import org.springframework.messaging.simp.SimpMessageSendingOperations;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public abstract class SmartDevice<T, U> implements DeviceService {

    @Autowired
    protected SimpMessageSendingOperations messaging;
    @Autowired
    protected DeviceRegistry deviceRegistry;
    @Autowired
    protected ApplicationEventPublisher eventPublisher;
    @Autowired
    protected DiscordServiceBE discordServiceBE;
    @Autowired
    protected Environment env;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected AppVariablesService appVariablesService;
    @Autowired
    protected EventLogService eventLog;

    protected boolean active = false;
    protected boolean state = false;
    protected boolean rebootMonitor = true;

    private record Reading(double value, Instant at) {}
    private final Map<String, Reading> latest = new ConcurrentHashMap<>();


    protected final String deviceName;
    protected abstract String provideName();

    protected final String pairName;
    protected abstract String pairedWithName();

    protected Class<T> deviceModelType;
    protected abstract Class<T> provideDeviceModel();

    protected Class<U> clientModelType;
    protected abstract Class<U> provideClientModel();


    protected SmartDevice() {
        this.deviceName = provideName();
        this.pairName = pairedWithName();
        this.deviceModelType = provideDeviceModel();
        this.clientModelType = provideClientModel();
    }

    @PostConstruct
    public void init() {
        loadVariables();
    }
    protected abstract void loadVariables();


    @Value("${discord.channel.id.reboot-log}")
    protected String discordChannelIdRebootLog;


    @Override
    public void rebootDev(String dest) {
        messaging.convertAndSend("/topic/" + dest + "/reboot", "{\"relayRestart\":true}");
        log.info("restart device: " + dest);
        if (Arrays.asList(env.getActiveProfiles()).contains("prod")) {
            discordServiceBE.sendMessage(dest, discordChannelIdRebootLog);
        }
    }

    public void selfRebootDev(String dest) {
        messaging.convertAndSend("/topic/" + dest + "/selfReboot", "{\"relayRestart\":true}");
        log.info("self reboot device: " + dest);
        if (Arrays.asList(env.getActiveProfiles()).contains("prod")) {
            discordServiceBE.sendMessage(dest, discordChannelIdRebootLog);
        }
    }



    @Override
    public String getName() {
        return deviceName;
    }


    @Override
    public void handle(byte[] payload) {
        active = true;
        state = true;
        try {
            T data = objectMapper.readValue(payload, deviceModelType);
            handleDeviceData(data);
        } catch (IOException e) {
            throw new RuntimeException("Invalid JSON payload", e);
        }
        //log.info("map: {}", String.valueOf(map));
    }
    protected abstract void handleDeviceData(T data);

    @Override
    public void handleCommand(byte[] payload) {
        if (clientModelType == null) {
            throw new IllegalStateException("clientModelType is not initialized for device: " + deviceName);
        }
        //String json = new String(payload, StandardCharsets.UTF_8);
        //log.info("map: {}", json);
        try {
            U data = objectMapper.readValue(payload, clientModelType);
            handleClientData(data);
        } catch (IOException e) {
            throw new RuntimeException("Invalid JSON payload", e);
        }
    }
    protected abstract void handleClientData(U data);

    /** Call from the device's message handler. Key = sensor_snapshot column name. */
    protected void report(String column, double value) {
        latest.put(column, new Reading(value, Instant.now()));
    }
    /** Override if this device reports less often than every few minutes. */
    protected Duration staleAfter() {
        return Duration.ofMinutes(3);
    }
    @Override
    public Map<String, Double> currentReadings() {
        Instant cutoff = Instant.now().minus(staleAfter());
        Map<String, Double> out = new HashMap<>();
        latest.forEach((column, r) -> {
            if (r.at().isAfter(cutoff)) out.put(column, r.value());
        });
        return out;
    }

    @Override
    public boolean getState() {
        return state;
    }

    @Override
    public void setState(boolean b) {
        state = b;
    }

    @Override
    public boolean getActive() {
        return active;
    }

    @Override
    public void setActive(boolean b) {
        active = b;
    }

    @Override
    public boolean getRebootMonitor() {
        return rebootMonitor;
    }

    @Override
    public void setRebootMonitor(boolean b) {
        rebootMonitor = b;
    }
}
