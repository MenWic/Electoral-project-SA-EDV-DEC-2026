package gt.edu.cunoc.electoral.elections.usecases.getelection.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "consultar elección": calendario, estado y estado de publicación (público)
@Service
public class GetElectionUseCase {
    private final IElectionRepository elections;

    public GetElectionUseCase(IElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional(readOnly = true)
    public ElectionDetails execute(GetElectionQuery query) {
        return elections.findByCode(query.code()).map(ElectionDetails::of).orElseThrow(ElectionNotFoundException::new);
    }
}
