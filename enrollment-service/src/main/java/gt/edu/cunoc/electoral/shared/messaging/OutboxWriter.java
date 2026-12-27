package gt.edu.cunoc.electoral.shared.messaging;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

// Guarda cada evento junto con el cambio que lo origina: se confirman los dos o ninguno
@Component
class OutboxWriter {
    private final JdbcClient jdbc;
    private final ObjectMapper json;
    private final Clock clock;

    OutboxWriter(JdbcClient jdbc, ObjectMapper json, Clock clock) {
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
    }

    // @EventListener corre antes del commit. MANDATORY: publicar sin transacción falla en lugar de perder la garantía
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(OutgoingEvent event) {
        Instant now = clock.instant();
        var envelope = new EventEnvelope(UUID.randomUUID(), event.type(), event.version(), now,
                json.valueToTree(event));
        jdbc.sql("""
                INSERT INTO messaging.outbox_events (event_id, type, envelope, trace_id, created_at)
                VALUES (:eventId, :type, :envelope, :traceId, :now)
                """)
                .param("eventId", envelope.eventId())
                .param("type", envelope.type())
                .param("envelope", json.writeValueAsString(envelope))
                .param("traceId", MDC.get("traceId"))
                .param("now", OffsetDateTime.ofInstant(now, ZoneOffset.UTC))
                .update();
    }
}
