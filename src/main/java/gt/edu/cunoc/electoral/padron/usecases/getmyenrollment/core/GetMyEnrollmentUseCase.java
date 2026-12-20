package gt.edu.cunoc.electoral.padron.usecases.getmyenrollment.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.padron.core.exception.EnrollmentNotFoundException;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPlacement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "mi empadronamiento": dónde vota el ciudadano autenticado
@Service
public class GetMyEnrollmentUseCase {
    private final IElectionLookup elections;
    private final IEnrollmentQueryRepository queries;

    public GetMyEnrollmentUseCase(IElectionLookup elections, IEnrollmentQueryRepository queries) {
        this.elections = elections;
        this.queries = queries;
    }

    @Transactional(readOnly = true)
    public EnrollmentPlacement execute(GetMyEnrollmentQuery query) {
        Long electionId = elections.getByCode(query.electionCode()).id();
        return queries.placementOf(electionId, query.citizenAccountId())
                .orElseThrow(EnrollmentNotFoundException::new);
    }
}
