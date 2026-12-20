package gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.core;

import gt.edu.cunoc.electoral.partidos.core.RequestReader;
import org.springframework.stereotype.Service;

// Caso de uso GetCandidacy.
@Service
public class GetCandidacyUseCase {
    private final RequestReader service;

    public GetCandidacyUseCase(RequestReader service) {
        this.service = service;
    }

    public Object execute(GetCandidacyQuery input) {
        return service.candidate(input.id(), input.actor());
    }
}
