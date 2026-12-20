package gt.edu.cunoc.electoral.partidos.usecases.myrequests.core;

import gt.edu.cunoc.electoral.partidos.core.RequestReader;
import gt.edu.cunoc.electoral.partidos.core.readmodel.OwnRequests;
import org.springframework.stereotype.Service;

// Caso de uso MyRequests.
@Service
public class MyRequestsUseCase {
    private final RequestReader service;

    public MyRequestsUseCase(RequestReader service) {
        this.service = service;
    }

    public OwnRequests execute(MyRequestsQuery input) {
        return service.mine(input.code(), input.accountId());
    }
}
