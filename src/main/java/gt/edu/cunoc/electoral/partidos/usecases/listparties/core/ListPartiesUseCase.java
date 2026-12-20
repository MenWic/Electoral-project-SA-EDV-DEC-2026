package gt.edu.cunoc.electoral.partidos.usecases.listparties.core;

import gt.edu.cunoc.electoral.partidos.core.RequestReader;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import java.util.List;
import org.springframework.stereotype.Service;

// Caso de uso ListParties.
@Service
public class ListPartiesUseCase {
    private final RequestReader service;

    public ListPartiesUseCase(RequestReader service) {
        this.service = service;
    }

    public List<PartyView> execute(ListPartiesQuery input) {
        return service.parties(input.code(), input.status(), input.actor(), input.page(), input.size());
    }
}
