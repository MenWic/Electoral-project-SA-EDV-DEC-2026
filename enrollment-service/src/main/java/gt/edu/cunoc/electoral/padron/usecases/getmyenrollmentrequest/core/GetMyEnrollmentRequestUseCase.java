package gt.edu.cunoc.electoral.padron.usecases.getmyenrollmentrequest.core;

import gt.edu.cunoc.electoral.padron.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.padron.core.exception.EnrollmentRequestNotFoundException;
import gt.edu.cunoc.electoral.padron.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentRequestQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.domain.ElectionCopy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "mi solicitud de empadronamiento": la más reciente del ciudadano autenticado
@Service
public class GetMyEnrollmentRequestUseCase {
    private final IElectionCopyRepository elections;
    private final IEnrollmentRequestQueryRepository requests;

    public GetMyEnrollmentRequestUseCase(IElectionCopyRepository elections,
            IEnrollmentRequestQueryRepository requests) {
        this.elections = elections;
        this.requests = requests;
    }

    @Transactional(readOnly = true)
    public EnrollmentRequestDetails execute(GetMyEnrollmentRequestQuery query) {
        ElectionCopy election = elections.findByCode(query.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        return requests.findLatestOf(election.electionId(), query.citizenAccountId())
                .orElseThrow(EnrollmentRequestNotFoundException::new);
    }
}
