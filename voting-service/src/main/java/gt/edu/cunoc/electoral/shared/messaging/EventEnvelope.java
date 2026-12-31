package gt.edu.cunoc.electoral.shared.messaging;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

// Sobre común de los eventos entre servicios. eventId identifica al evento, no al envío: si se repite, es el mismo
public record EventEnvelope(UUID eventId, String type, int version, Instant occurredAt, JsonNode data) { }
