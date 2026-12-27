package gt.edu.cunoc.electoral.padron.usecases.getmyenrollment.core;

import gt.edu.cunoc.electoral.padron.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.padron.core.exception.EnrollmentNotFoundException;
import gt.edu.cunoc.electoral.padron.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPlacement;
import gt.edu.cunoc.electoral.padron.domain.ElectionCopy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "mi empadronamiento": dónde vota el ciudadano autenticado
@Service
public class GetMyEnrollmentUseCase {
    private final IElectionCopyRepository elections;
    private final IEnrollmentQueryRepository queries;

    public GetMyEnrollmentUseCase(IElectionCopyRepository elections, IEnrollmentQueryRepository queries) {
        this.elections = elections;
        this.queries = queries;
    }

    @Transactional(readOnly = true)
    public EnrollmentPlacement execute(GetMyEnrollmentQuery query) {
        ElectionCopy election = elections.findByCode(query.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        return queries.placementOf(election.electionId(), query.citizenAccountId())
                .orElseThrow(EnrollmentNotFoundException::new);
    }
}
