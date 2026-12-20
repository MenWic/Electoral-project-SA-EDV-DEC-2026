package gt.edu.cunoc.electoral.partidos.usecases.getparty.core;

import gt.edu.cunoc.electoral.partidos.core.RequestReader;
import org.springframework.stereotype.Service;

// Caso de uso GetParty.
@Service
public class GetPartyUseCase {
    private final RequestReader service;

    public GetPartyUseCase(RequestReader service) {
        this.service = service;
    }

    public Object execute(GetPartyQuery input) {
        return service.party(input.id(), input.actor());
    }
}
