package gt.edu.cunoc.electoral.shared.messaging;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

// Paso común de todo consumidor. RabbitMQ entrega al menos una vez: se anota el evento y se aplica su efecto en la
// misma transacción, así un repetido se descarta y un fallo no deja el evento marcado como procesado
@Component
@Slf4j
public class IncomingEvents {
    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;

    IncomingEvents(JdbcClient jdbc, TransactionTemplate transactions) {
        this.jdbc = jdbc;
        this.transactions = transactions;
    }

    public void handle(EventEnvelope event, String traceId, Runnable effect) {
        MDC.put("traceId", traceId);
        try {
            transactions.executeWithoutResult(status -> applyOnce(event, effect));
        } finally {
            MDC.remove("traceId");
        }
    }

    private void applyOnce(EventEnvelope event, Runnable effect) {
        if (!isFirstDelivery(event)) {
            log.info("Evento repetido, se descarta: {} {}", event.type(), event.eventId());
            return;
        }
        effect.run();
        log.info("Evento procesado: {} {}", event.type(), event.eventId());
    }

    // Decide la llave primaria: si dos copias llegan a la vez, solo una inserta la fila
    private boolean isFirstDelivery(EventEnvelope event) {
        return jdbc.sql("""
                INSERT INTO messaging.processed_events (event_id, processed_at)
                VALUES (:eventId, CURRENT_TIMESTAMP)
                ON CONFLICT ON CONSTRAINT pk_processed_events DO NOTHING
                """).param("eventId", event.eventId()).update() == 1;
    }
}
