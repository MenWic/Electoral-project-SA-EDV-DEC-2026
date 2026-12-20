package gt.edu.cunoc.electoral.partidos.usecases.listcandidacies.core;

import gt.edu.cunoc.electoral.partidos.core.RequestReader;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidateView;
import java.util.List;
import org.springframework.stereotype.Service;

// Caso de uso ListCandidacies.
@Service
public class ListCandidaciesUseCase {
    private final RequestReader service;

    public ListCandidaciesUseCase(RequestReader service) {
        this.service = service;
    }

    public List<CandidateView> execute(ListCandidaciesQuery input) {
        return service.candidates(input.code(), input.status(), input.actor(), input.position(),
                input.municipalityCode(), input.page(), input.size());
    }
}
