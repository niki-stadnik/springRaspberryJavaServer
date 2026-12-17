package net.github.nikistadnik.springRaspberryJavaServer.discord;

import lombok.extern.slf4j.Slf4j;
import net.github.nikistadnik.springRaspberryJavaServer.service.FrigateCameraService;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.doorman.DoormanDoorBellEvent;
import net.github.nikistadnik.springRaspberryJavaServer.smartDevices.doorman.DoormanDoorRfidEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;


@Slf4j
@Service
public class DiscordServiceBE {
    private final WebClient client;

    private final FrigateCameraService frigateCameraService;

    public DiscordServiceBE(@Value("${discord.bot.token}") String botToken, FrigateCameraService frigateCameraService) {
        this.client = WebClient.builder()
                .baseUrl("https://discord.com/api/v10")
                .defaultHeader("Authorization", "Bot " + botToken)
                .build();
        this.frigateCameraService = frigateCameraService;
    }

    @Value("${discord.channel.id.doorbell}")
    String discordChannelIdDoorbell;

    @EventListener
    public void sendDoorbellToDiscord(DoormanDoorBellEvent event) {
        String channelId = discordChannelIdDoorbell;
        String messageText = "Someone at the door!";
        if (event.held() > 0) {
            messageText = "Rang for: " + event.held() + " seconds";
            frigateCameraService.createEvent("pi_cam", "DoorBell", "Someone at the door! Rang for: " + event.held() + " seconds", 5);
            sendMessageAndVideoToDiscord(messageText, channelId, "pi_cam");
        }else{
            sendMessageAndImageToDiscord(messageText, channelId, "pi_cam");
        }
    }


    @Value("${rfid.exclude}")
    List<String> rfidExclude;

    @EventListener
    @Async
    public void sendRfidToDiscord(DoormanDoorRfidEvent event) {
        String channelId = discordChannelIdDoorbell;


        if (!rfidExclude.contains(event.rfid())) {
            String messageText = "RFID unlock by: " + event.rfid();
            log.info("Sending RFID unlock message to Discord: {}", messageText);

            sendMessageAndImageToDiscord(messageText, channelId, "pi_cam");
            frigateCameraService.createEvent("pi_cam", "RFID", "door unlocked", 5);
            sendMessageAndVideoToDiscord("", channelId, "pi_cam");
        }
    }


    public void sendMessage(String content, String channelId) {

        String imageUrl = "https://i.imgur.com/nhRH5Vu.jpeg"; // ← your image URL

        // Build payload as a Map (so WebClient converts it properly)
        Map<String, Object> embed = Map.of(
                "title", "Check out this picture!",
                "image", Map.of("url", imageUrl)
        );
        Map<String, Object> payload = Map.of(
                //"embeds", List.of(embed),
                "content", content
        );

        try {
            String response = client.post()
                    .uri("/channels/{channelId}/messages", channelId)
                    .bodyValue(payload)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, resp ->
                            resp.bodyToMono(String.class)
                                    .defaultIfEmpty("")
                                    .flatMap(body -> Mono.error(new DiscordApiException(
                                            Objects.requireNonNull(HttpStatus.resolve(resp.statusCode().value())), body)))
                    )
                    .bodyToMono(String.class)
                    .block();

            log.info("Discord response: {}", response);
        } catch (WebClientResponseException e) {
            log.error("Discord API error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (DiscordApiException e) {
            log.info("Discord API error: {}", e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public void sendMessageAndImageToDiscord(String messageText, String channelId, String cameraName) {
        byte[] imageBytes = null;

        try {
            imageBytes = frigateCameraService.getFreshImage(cameraName);
        } catch (Exception e) {
            log.info("Frigate media unavailable, sending text-only Discord alert: {}", e.getMessage());
        }

        try {
            Map<String, Object> payload = Map.of("content", messageText);
            BodyInserters.MultipartInserter multipart = BodyInserters.fromMultipartData("payload_json", payload);

            if (imageBytes != null && imageBytes.length > 0) {
                multipart.with("files[0]", new ByteArrayResource(imageBytes) {
                    @Override
                    public String getFilename() {
                        return "doorcam.jpg";
                    }
                });
            }

            // Send the request to Discord
            String response = client.post()
                    .uri("/channels/{channelId}/messages", channelId)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(multipart)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, resp ->
                            resp.bodyToMono(String.class)
                                    .flatMap(body -> Mono.error(new DiscordApiException(
                                            Objects.requireNonNull(HttpStatus.resolve(resp.statusCode().value())), body)))
                    )
                    .bodyToMono(String.class)
                    .block();


            log.info("Discord response: {}", response);
        } catch (WebClientResponseException e) {
            log.error("Discord API error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (DiscordApiException e) {
            log.info("Discord API error: {}", e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public void sendMessageAndVideoToDiscord(String messageText, String channelId, String cameraName){
        byte[] clipBytes = null;
        long now = Instant.now().getEpochSecond();

        try {
            Map<String, Object> payload = Map.of("content", messageText);
            BodyInserters.MultipartInserter multipart = BodyInserters.fromMultipartData("payload_json", payload);

            try {
                long start = now - 2;
                long end = now + 6;
                clipBytes = frigateCameraService.waitForClip(cameraName, start, end, Duration.ofSeconds(20));
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.warn("Clip failed: {}", e.getMessage());
            }
            if (clipBytes != null && clipBytes.length > 0) {
                multipart.with("files[0]", new ByteArrayResource(clipBytes) {
                    @Override
                    public String getFilename() {
                        return "doorcam.mp4";
                    }
                });
            }

            // Send the request to Discord
            String response = client.post()
                    .uri("/channels/{channelId}/messages", channelId)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(multipart)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, resp ->
                            resp.bodyToMono(String.class)
                                    .flatMap(body -> Mono.error(new DiscordApiException(
                                            Objects.requireNonNull(HttpStatus.resolve(resp.statusCode().value())), body)))
                    )
                    .bodyToMono(String.class)
                    .block();

            log.info("Discord response: {}", response);
        } catch (WebClientResponseException e) {
            log.error("Discord API error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (DiscordApiException e) {
            log.info("Discord API error: {}", e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public static class DiscordApiException extends RuntimeException {
        private final HttpStatus status;

        public DiscordApiException(HttpStatus status, String body) {
            super("Discord API error " + status.value() + ": " + body);
            this.status = status;
        }

        public HttpStatus getStatus() {
            return status;
        }
    }
}