package gt.edu.cunoc.electoral.shared.messaging;

import java.time.Instant;
import java.util.UUID;

// Sobre común de los eventos entre servicios. eventId identifica al evento, no al envío: si se repite, es el mismo
record EventEnvelope(UUID eventId, String type, int version, Instant occurredAt, OutgoingEvent data) { }
