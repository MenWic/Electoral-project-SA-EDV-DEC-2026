package gt.edu.cunoc.electoral.padron.usecases.listenrollmentrequests.core;

import gt.edu.cunoc.electoral.padron.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.padron.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentRequestQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.domain.ElectionCopy;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "ejecuciones de la SAGA" (admin): las más recientes primero, con filtro por estado
@Service
public class ListEnrollmentRequestsUseCase {
    private final IElectionCopyRepository elections;
    private final IEnrollmentRequestQueryRepository requests;

    public ListEnrollmentRequestsUseCase(IElectionCopyRepository elections,
            IEnrollmentRequestQueryRepository requests) {
        this.elections = elections;
        this.requests = requests;
    }

    @Transactional(readOnly = true)
    public List<EnrollmentRequestDetails> execute(ListEnrollmentRequestsQuery query) {
        ElectionCopy election = elections.findByCode(query.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        return requests.search(election.electionId(), query.status(), query.page(), query.size());
    }
}
