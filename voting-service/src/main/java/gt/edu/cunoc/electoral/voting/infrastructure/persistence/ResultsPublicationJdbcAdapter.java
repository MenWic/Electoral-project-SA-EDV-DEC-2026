package gt.edu.cunoc.electoral.voting.infrastructure.persistence;

import gt.edu.cunoc.electoral.voting.core.port.out.IResultsPublicationRepository;
import gt.edu.cunoc.electoral.voting.domain.PublicationStatus;
import gt.edu.cunoc.electoral.voting.domain.ResultsPublication;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Estado de publicación con SQL propio: una fila por elección desde que se publican los preliminares
@Component
class ResultsPublicationJdbcAdapter implements IResultsPublicationRepository {
    private final JdbcClient jdbc;

    ResultsPublicationJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public ResultsPublication findByElection(Long electionId) {
        PublicationStatus status = jdbc.sql("""
                SELECT status FROM voting.results_publications WHERE election_id = :electionId
                """)
            .param("electionId", electionId)
            .query(PublicationStatus.class)
            .optional()
            .orElse(PublicationStatus.SIN_PUBLICAR);
        return new ResultsPublication(electionId, status);
    }

    @Override
    public void save(ResultsPublication publication) {
        jdbc.sql("""
                INSERT INTO voting.results_publications (election_id, status) VALUES (:electionId, :status)
                ON CONFLICT ON CONSTRAINT pk_results_publications DO UPDATE SET status = excluded.status
                """)
            .param("electionId", publication.getElectionId())
            .param("status", publication.getStatus().name())
            .update();
    }
}
