package gt.edu.cunoc.electoral.padron.usecases.myenrollment.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.padron.core.exception.EnrollmentNotFoundException;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPlacement;
import org.springframework.stereotype.Service;

// Caso de uso "mi empadronamiento": dónde vota el ciudadano autenticado.
@Service
public class MyEnrollmentUseCase {
    private final IElectionLookup elections;
    private final IEnrollmentQueryRepository queries;

    public MyEnrollmentUseCase(IElectionLookup elections, IEnrollmentQueryRepository queries) {
        this.elections = elections;
        this.queries = queries;
    }

    public EnrollmentPlacement execute(MyEnrollmentQuery query) {
        Long electionId = elections.findByCode(query.electionCode()).orElseThrow(ElectionNotFoundException::new).id();
        return queries.placementOf(electionId, query.citizenAccountId())
                .orElseThrow(EnrollmentNotFoundException::new);
    }
}
