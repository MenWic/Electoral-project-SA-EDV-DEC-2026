package gt.edu.cunoc.electoral.padron.core.readmodel;

import gt.edu.cunoc.electoral.padron.domain.SagaStatus;
import gt.edu.cunoc.electoral.padron.domain.SagaStep;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// Una solicitud de empadronamiento con los pasos que cumplió y, si no se completó, su motivo
public record EnrollmentRequestDetails(UUID id, Long citizenAccountId, SagaStatus status, String failureReason,
        Instant startedAt, List<SagaStep> steps) {
}
