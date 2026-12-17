package net.github.nikistadnik.springRaspberryJavaServer.eventLog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface EventLogRepository extends JpaRepository<EventLog, Long> {

    /** Latest STATE_CHANGE per device+attribute at or before time t: the "freeze frame". */
    @Query(value = """
        SELECT DISTINCT ON (device_id, attribute) *
        FROM event_log
        WHERE event_type = 'STATE_CHANGE' AND occurred_at <= :t
        ORDER BY device_id, attribute, occurred_at DESC
        """, nativeQuery = true)
    List<EventLog> findStateAt(@Param("t") Instant t);

    List<EventLog> findTop50ByOrderByOccurredAtDesc();   // for the UI event list
}
