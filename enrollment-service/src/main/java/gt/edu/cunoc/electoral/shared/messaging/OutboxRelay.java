package gt.edu.cunoc.electoral.shared.messaging;

import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Envía a RabbitMQ los eventos pendientes, en orden, y los marca cuando el broker confirma que los guardó
// Si el proceso cae entre la confirmación y la marca, se envían otra vez: el consumidor descarta el repetido
@Component
@Slf4j
class OutboxRelay {
    private static final int BATCH_SIZE = 50;
    private static final long CONFIRM_TIMEOUT_MILLIS = 5_000;

    private record PendingEvent(Long id, String type, String envelope, String traceId) { }

    private final JdbcClient jdbc;
    private final RabbitTemplate rabbit;

    OutboxRelay(JdbcClient jdbc, RabbitTemplate rabbit) {
        this.jdbc = jdbc;
        this.rabbit = rabbit;
    }

    // Sin transacción abierta: esperar a RabbitMQ no retiene una conexión de la base
    @Scheduled(fixedDelayString = "${electoral.outbox.interval}")
    void sendPending() {
        List<PendingEvent> pending = findPending();
        if (pending.isEmpty()) {
            return;
        }
        try {
            sendAndAwaitConfirmation(pending);
        } catch (AmqpException failure) {
            log.warn("RabbitMQ no confirmó {} evento(s), se reintentará: {}", pending.size(), failure.getMessage());
            return;
        }
        markPublished(pending);
        log.info("Outbox: {} evento(s) enviados", pending.size());
    }

    private List<PendingEvent> findPending() {
        return jdbc.sql("""
                SELECT id, type, envelope, trace_id
                  FROM messaging.outbox_events
                 WHERE published_at IS NULL
                 ORDER BY id LIMIT :size
                """).param("size", BATCH_SIZE).query(PendingEvent.class).list();
    }

    private void sendAndAwaitConfirmation(List<PendingEvent> events) {
        rabbit.invoke(channel -> {
            events.forEach(event -> channel.send(EventTopology.EXCHANGE, event.type(), toMessage(event)));
            channel.waitForConfirmsOrDie(CONFIRM_TIMEOUT_MILLIS);
            return null;
        });
    }

    // Spring marca el mensaje como persistente: sobrevive a un reinicio de RabbitMQ
    private static Message toMessage(PendingEvent event) {
        return MessageBuilder.withBody(event.envelope().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setHeaderIfAbsent("X-Trace-Id", event.traceId())
                .build();
    }

    private void markPublished(List<PendingEvent> events) {
        jdbc.sql("UPDATE messaging.outbox_events SET published_at = CURRENT_TIMESTAMP WHERE id IN (:ids)")
                .param("ids", events.stream().map(PendingEvent::id).toList())
                .update();
    }
}
