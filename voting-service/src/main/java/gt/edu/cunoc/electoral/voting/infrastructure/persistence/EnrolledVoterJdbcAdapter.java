package gt.edu.cunoc.electoral.voting.infrastructure.persistence;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.core.readmodel.MunicipalityEnrollment;
import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Copia de los empadronados con SQL propio, y sus totales por municipio
@Component
class EnrolledVoterJdbcAdapter implements IEnrolledVoterRepository {
    private final JdbcClient jdbc;

    EnrolledVoterJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void saveIfAbsent(EnrolledVoter voter) {
        jdbc.sql("""
                INSERT INTO voting.enrolled_voters (election_id, citizen_account_id, table_id, municipality_code)
                VALUES (:electionId, :citizenAccountId, :tableId, :municipalityCode)
                ON CONFLICT ON CONSTRAINT pk_enrolled_voters DO NOTHING
                """)
            .param("electionId", voter.electionId())
            .param("citizenAccountId", voter.citizenAccountId())
            .param("tableId", voter.tableId())
            .param("municipalityCode", voter.municipalityCode().value())
            .update();
    }

    @Override
    public Optional<EnrolledVoter> findVoter(Long electionId, Long citizenAccountId) {
        return jdbc.sql("""
                SELECT election_id, citizen_account_id, table_id, municipality_code
                FROM voting.enrolled_voters
                WHERE election_id = :electionId AND citizen_account_id = :citizenAccountId
                """)
            .param("electionId", electionId)
            .param("citizenAccountId", citizenAccountId)
            .query((rs, row) -> new EnrolledVoter(rs.getLong("election_id"), rs.getLong("citizen_account_id"),
                    rs.getLong("table_id"), new MunicipalityCode(rs.getString("municipality_code"))))
            .optional();
    }

    // Todo municipio con mesas tiene candidatura a alcaldía: sin ella la elección no se programa
    @Override
    public List<MunicipalityEnrollment> enrolledByMunicipality(Long electionId) {
        return jdbc.sql("""
                SELECT m.municipality_code, COUNT(v.citizen_account_id) AS enrolled
                FROM (SELECT DISTINCT municipality_code FROM voting.ballot_options
                      WHERE election_id = :electionId AND position = 'ALCALDIA') m
                LEFT JOIN voting.enrolled_voters v
                    ON v.election_id = :electionId AND v.municipality_code = m.municipality_code
                GROUP BY m.municipality_code
                ORDER BY m.municipality_code
                """)
            .param("electionId", electionId)
            .query(MunicipalityEnrollment.class)
            .list();
    }
}
