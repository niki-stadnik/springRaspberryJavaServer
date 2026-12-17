package net.github.nikistadnik.springRaspberryJavaServer.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class FrigateCameraService {
    private final WebClient go2rtcClient = WebClient.builder()
            .baseUrl("http://192.168.88.10:1984/api")
            .codecs(c -> c.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
            .build();
    public byte[] getFreshImage(String streamName) {
        return go2rtcClient.get()
                .uri("/frame.jpeg?src={src}", streamName)
                .retrieve()
                .bodyToMono(byte[].class)
                .block();
    }

    private final WebClient frigateClient = WebClient.builder()
            .baseUrl("http://192.168.88.10:30195/api")
            .codecs(c -> c.defaultCodecs().maxInMemorySize(20 * 1024 * 1024))
            .build();

    /**
     * Returns the current live JPEG frame from the camera.
     */
    public byte[] getLatestImage(String cameraName) {
        return frigateClient.get()
                .uri("/{camera}/latest.jpg?quality=90", cameraName)
                .accept(MediaType.IMAGE_JPEG)
                .retrieve()
                .bodyToMono(byte[].class)
                .block();
    }

    /**
     * Returns an MP4 clip for the given time range (epoch seconds).
     */
    public byte[] getClip(String cameraName, long startTs, long endTs) {
        return frigateClient.get()
                .uri("/{camera}/start/{start}/end/{end}/clip.mp4", cameraName, startTs, endTs)
                .retrieve()
                .bodyToMono(byte[].class)
                .block();
    }


    /**
     * Marks an event on Frigate's timeline (protecting the recording) and returns the eventId.
     */
    public String createEvent(String cameraName, String label, String subLabel, int durationSeconds) {
        Map<String, Object> body = Map.of(
                "sub_label", subLabel,
                "duration", durationSeconds,
                "include_recording", true
        );

        Map<String, Object> response = frigateClient.post()
                .uri("/events/{camera}/{label}/create", cameraName, label)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                .block();

        return response != null ? (String) response.get("event_id") : null;
    }

    /**
     * Returns the saved JPEG snapshot for a specific eventId.
     */
    public byte[] getEventImage(String eventId) {
        return frigateClient.get()
                .uri("/events/{eventId}/snapshot.jpg", eventId)
                .accept(MediaType.IMAGE_JPEG)
                .retrieve()
                .bodyToMono(byte[].class)
                .block();
    }

    /**
     * Returns an animated GIF preview for a specific eventId.
     * (Wait ~3-5 seconds after createEvent() so Frigate finishes generating it.)
     */
    public byte[] getEventGif(String eventId) {
        return frigateClient.get()
                .uri("/events/{eventId}/preview.gif", eventId)
                .retrieve()
                .bodyToMono(byte[].class)
                .block();
    }

    /**
     * Returns the recorded MP4 video clip for a specific eventId.
     * (Wait until the event duration finishes before calling.)
     */
    public byte[] getEventVideoClip(String eventId) {
        return frigateClient.get()
                .uri("/events/{eventId}/clip.mp4", eventId)
                .retrieve()
                .bodyToMono(byte[].class)
                .block();
    }



    /**
     * True when Frigate has a saved recording that reaches at least endTs.
     */
    public boolean recordingCovers(String camera, long startTs, long endTs) {
        List<Map<String, Object>> recs = frigateClient.get()
                .uri("/{camera}/recordings?after={a}&before={b}", camera, startTs, endTs + 30)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<List<Map<String, Object>>>() {})
                .block();
        if (recs == null) return false;
        return recs.stream()
                .map(r -> r.get("end_time"))
                .filter(Number.class::isInstance)
                .mapToDouble(o -> ((Number) o).doubleValue())
                .anyMatch(end -> end >= endTs);
    }

    /**
     * Polls twice per second until the clip is ready, or the timeout hits.
     * On timeout it returns whatever Frigate can give (maybe shorter), or null.
     */
    public byte[] waitForClip(String camera, long startTs, long endTs, Duration timeout)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        boolean coverageCheckWorks = true;

        while (System.currentTimeMillis() < deadline) {
            try {
                boolean ready;
                if (coverageCheckWorks) {
                    try {
                        ready = recordingCovers(camera, startTs, endTs);
                    } catch (Exception e) {
                        // endpoint missing or unexpected format: stop relying on it
                        log.warn("Coverage check unavailable, trying clip directly: {}", e.getMessage());
                        coverageCheckWorks = false;
                        ready = true;
                    }
                } else {
                    ready = true;
                }
                if (ready) {
                    byte[] clip = getClip(camera, startTs, endTs);
                    if (clip != null && clip.length > 0) return clip;
                }
            } catch (Exception e) {
                // 400 "no recordings yet", connection hiccup, etc.: keep looping
                log.debug("Clip not ready yet: {}", e.getMessage());
            }
            Thread.sleep(500);
        }

        try {
            return getClip(camera, startTs, endTs);   // last attempt, may be shorter
        } catch (Exception e) {
            log.warn("Clip unavailable after {}s: {}", timeout.toSeconds(), e.getMessage());
            return null;
        }
    }
}
