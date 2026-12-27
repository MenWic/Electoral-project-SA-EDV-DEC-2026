package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.domain.SagaStep;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;

// Paso de una SAGA y cuándo ocurrió
@Embeddable
record SagaStepEmbeddable(
        @Enumerated(EnumType.STRING) @Column(name = "name", nullable = false) SagaStep.Name name,
        @Column(name = "occurred_at", nullable = false) Instant occurredAt) {
}
