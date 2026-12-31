package gt.edu.cunoc.electoral.voting.usecases.publishresults.core;

import gt.edu.cunoc.electoral.voting.core.event.FinalResultsPublished;
import gt.edu.cunoc.electoral.voting.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.voting.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IResultsPublicationRepository;
import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import gt.edu.cunoc.electoral.voting.domain.ResultsPublication;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "publicar resultados": primero los preliminares y después los definitivos, con el mismo escrutinio
// Los definitivos avisan a electoral-api, que lleva la elección a PUBLICADA
@Service
@Slf4j
public class PublishResultsUseCase {
    private final IElectionCopyRepository elections;
    private final IResultsPublicationRepository publications;
    private final ApplicationEventPublisher events;

    public PublishResultsUseCase(IElectionCopyRepository elections, IResultsPublicationRepository publications,
            ApplicationEventPublisher events) {
        this.elections = elections;
        this.publications = publications;
        this.events = events;
    }

    @Transactional
    public PublishResultsResult execute(PublishResultsCommand command) {
        // Con la fila bloqueada, dos publicaciones simultáneas no pasan las dos
        ElectionCopy election = elections.findByCodeForUpdate(command.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        election.requireClosed();
        ResultsPublication publication = publications.findByElection(election.getElectionId());
        switch (command.release()) {
            case PRELIMINAR -> publication.publishPreliminary();
            case DEFINITIVO -> {
                publication.publishFinal();
                events.publishEvent(new FinalResultsPublished(election.getElectionId()));
            }
        }
        publications.save(publication);
        log.info("Elección {}: resultados en {}", election.getCode(), publication.getStatus());
        return new PublishResultsResult(election.getCode(), publication.getStatus().name());
    }
}
