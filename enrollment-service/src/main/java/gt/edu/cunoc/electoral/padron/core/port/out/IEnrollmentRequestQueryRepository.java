package gt.edu.cunoc.electoral.padron.core.port.out;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.domain.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Lecturas de las ejecuciones de la SAGA. Para quien consulta son solicitudes de empadronamiento
public interface IEnrollmentRequestQueryRepository {

    Optional<EnrollmentRequestDetails> findById(Long electionId, UUID requestId);

    Optional<EnrollmentRequestDetails> findLatestOf(Long electionId, Long citizenAccountId);

    // status null = todas
    List<EnrollmentRequestDetails> search(Long electionId, SagaStatus status, int page, int size);
}
