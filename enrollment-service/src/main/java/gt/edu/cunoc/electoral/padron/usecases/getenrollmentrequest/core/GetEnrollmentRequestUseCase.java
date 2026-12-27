package gt.edu.cunoc.electoral.padron.usecases.getenrollmentrequest.core;

import gt.edu.cunoc.electoral.padron.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.padron.core.exception.EnrollmentRequestNotFoundException;
import gt.edu.cunoc.electoral.padron.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentRequestQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.domain.ElectionCopy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "consultar una solicitud" por su id. Una ajena responde igual que una inexistente, para no revelarla
@Service
public class GetEnrollmentRequestUseCase {
    private final IElectionCopyRepository elections;
    private final IEnrollmentRequestQueryRepository requests;

    public GetEnrollmentRequestUseCase(IElectionCopyRepository elections,
            IEnrollmentRequestQueryRepository requests) {
        this.elections = elections;
        this.requests = requests;
    }

    @Transactional(readOnly = true)
    public EnrollmentRequestDetails execute(GetEnrollmentRequestQuery query) {
        ElectionCopy election = elections.findByCode(query.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        return requests.findById(election.electionId(), query.requestId())
                .filter(request -> query.actor().isAdmin()
                        || request.citizenAccountId().equals(query.actor().accountId()))
                .orElseThrow(EnrollmentRequestNotFoundException::new);
    }
}
