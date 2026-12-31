package gt.edu.cunoc.electoral.voting.infrastructure.persistence;

import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import gt.edu.cunoc.electoral.voting.core.exception.AlreadyVotedException;
import gt.edu.cunoc.electoral.voting.core.port.out.IParticipationRepository;
import gt.edu.cunoc.electoral.voting.domain.Participation;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Participación con SQL propio. La PK gana la carrera de dos votos simultáneos del mismo ciudadano y se
// traduce a 409
@Component
class ParticipationJdbcAdapter implements IParticipationRepository {
    private final JdbcClient jdbc;

    ParticipationJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean exists(Long electionId, Long citizenAccountId) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM voting.participations
                               WHERE election_id = :electionId AND citizen_account_id = :citizenAccountId)
                """)
            .param("electionId", electionId)
            .param("citizenAccountId", citizenAccountId)
            .query(Boolean.class)
            .single();
    }

    @Override
    public void save(Participation participation) {
        try {
            jdbc.sql("""
                    INSERT INTO voting.participations (election_id, citizen_account_id, table_id)
                    VALUES (:electionId, :citizenAccountId, :tableId)
                    """)
                .param("electionId", participation.electionId())
                .param("citizenAccountId", participation.citizenAccountId())
                .param("tableId", participation.tableId())
                .update();
        } catch (DataIntegrityViolationException violation) {
            if (ConstraintNames.matches(violation, "pk_participations")) {
                throw new AlreadyVotedException();
            }
            throw violation;
        }
    }
}
