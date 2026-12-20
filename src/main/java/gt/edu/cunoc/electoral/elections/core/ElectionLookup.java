package gt.edu.cunoc.electoral.elections.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ResultsPublication;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Publica a otros módulos un resumen de la elección, sin exponer el agregado.
@Component
class ElectionLookup implements IElectionLookup {
    private final IElectionRepository elections;

    ElectionLookup(IElectionRepository elections) {
        this.elections = elections;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ElectionSummary> findByCode(String code) {
        return elections.findByCode(code).map(ElectionLookup::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ElectionSummary> findById(Long id) {
        return elections.findById(id).map(ElectionLookup::toSummary);
    }

    private static ElectionSummary toSummary(Election election) {
        var publication = election.publicationState();
        return new ElectionSummary(election.getId(), election.getCode(), election.getName(),
                election.getStatus().name(), election.getCalendar().enrollmentDeadline(),
                election.getCalendar().startsAt(), election.getCalendar().closesAt(),
                publication == null ? null : ResultsPublication.valueOf(publication.name()));
    }
}
