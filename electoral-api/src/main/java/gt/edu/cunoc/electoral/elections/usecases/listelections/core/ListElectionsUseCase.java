package gt.edu.cunoc.electoral.elections.usecases.listelections.core;

import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "listar elecciones" (público). Son pocas: una viva y las publicadas, sin paginar
@Service
public class ListElectionsUseCase {
    private final IElectionRepository elections;

    public ListElectionsUseCase(IElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional(readOnly = true)
    public List<ElectionDetails> execute() {
        return elections.findAllNewestFirst().stream().map(ElectionDetails::of).toList();
    }
}
