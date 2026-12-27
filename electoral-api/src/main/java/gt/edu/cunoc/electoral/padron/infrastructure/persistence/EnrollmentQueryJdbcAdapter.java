package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.core.moduleapi.IEnrollmentLookup;
import gt.edu.cunoc.electoral.padron.core.moduleapi.IEnrollmentStats;
import gt.edu.cunoc.electoral.padron.core.moduleapi.MunicipalityEnrollment;
import gt.edu.cunoc.electoral.padron.core.moduleapi.VoterPlacement;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentFilter;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPage;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPlacement;
import gt.edu.cunoc.electoral.padron.core.readmodel.TableOccupancy;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.core.simple.JdbcClient.StatementSpec;
import org.springframework.stereotype.Component;

// Lecturas del padrón con SQL propio. Los filtros opcionales viajan como parámetros con nombre
// (CAST para que PostgreSQL conozca su tipo aunque sean null), nunca concatenados
@Component
class EnrollmentQueryJdbcAdapter implements IEnrollmentQueryRepository, IEnrollmentLookup, IEnrollmentStats {
    private static final String FILTERS = """
            WHERE s.election_id = :electionId
              AND (CAST(:departmentCode AS text) IS NULL OR s.department_code = :departmentCode)
              AND (CAST(:municipalityCode AS text) IS NULL OR s.municipality_code = :municipalityCode)
              AND (CAST(:centerCode AS text) IS NULL OR s.center_code = :centerCode)
              AND (CAST(:tableCode AS text) IS NULL OR s.table_code = :tableCode)
            """;

    private final JdbcClient jdbc;

    EnrollmentQueryJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<EnrollmentPlacement> placementOf(Long electionId, Long citizenAccountId) {
        return jdbc.sql("""
                SELECT e.municipality_code, s.center_code, s.center_name, s.center_address, s.table_code,
                       e.enrolled_at
                FROM padron.enrollments e
                JOIN padron.table_seats s ON s.id = e.table_seat_id
                WHERE e.election_id = :electionId AND e.citizen_account_id = :citizenAccountId
                """)
            .param("electionId", electionId)
            .param("citizenAccountId", citizenAccountId)
            .query((rs, row) -> new EnrollmentPlacement(rs.getString("municipality_code"),
                    rs.getString("center_code"), rs.getString("center_name"), rs.getString("center_address"),
                    rs.getString("table_code"), rs.getTimestamp("enrolled_at").toInstant()))
            .optional();
    }

    @Override
    public Optional<VoterPlacement> findVoter(Long electionId, Long citizenAccountId) {
        return jdbc.sql("""
                SELECT s.table_id, e.municipality_code
                FROM padron.enrollments e
                JOIN padron.table_seats s ON s.id = e.table_seat_id
                WHERE e.election_id = :electionId AND e.citizen_account_id = :citizenAccountId
                """)
            .param("electionId", electionId)
            .param("citizenAccountId", citizenAccountId)
            .query((rs, row) -> new VoterPlacement(rs.getLong("table_id"), rs.getString("municipality_code")))
            .optional();
    }

    @Override
    public List<MunicipalityEnrollment> enrolledByMunicipality(Long electionId) {
        return jdbc.sql("""
                SELECT s.municipality_code, COALESCE(SUM(s.occupied), 0) AS enrolled
                FROM padron.table_seats s
                WHERE s.election_id = :electionId
                GROUP BY s.municipality_code
                ORDER BY s.municipality_code
                """)
            .param("electionId", electionId)
            .query((rs, row) -> new MunicipalityEnrollment(rs.getString("municipality_code"), rs.getLong("enrolled")))
            .list();
    }

    @Override
    public EnrollmentPage search(Long electionId, EnrollmentFilter filter, int page, int size) {
        long totalEnrolled = withFilter(jdbc.sql("""
                SELECT COUNT(*) FROM padron.enrollments e
                JOIN padron.table_seats s ON s.id = e.table_seat_id
                """ + FILTERS), electionId, filter).query(Long.class).single();
        long totalCapacity = withFilter(jdbc.sql("SELECT COALESCE(SUM(s.capacity), 0) FROM padron.table_seats s "
                + FILTERS), electionId, filter).query(Long.class).single();
        List<EnrollmentPage.Row> rows = withFilter(jdbc.sql("""
                SELECT e.citizen_cui, s.department_code, s.municipality_code, s.center_code, s.table_code,
                       e.enrolled_at
                FROM padron.enrollments e
                JOIN padron.table_seats s ON s.id = e.table_seat_id
                """ + FILTERS + """
                ORDER BY s.municipality_code, s.center_code, s.table_code, e.id
                LIMIT :size OFFSET :offset
                """), electionId, filter)
            .param("size", size)
            .param("offset", (long) page * size)
            .query((rs, row) -> new EnrollmentPage.Row(rs.getString("citizen_cui"), rs.getString("department_code"),
                    rs.getString("municipality_code"), rs.getString("center_code"), rs.getString("table_code"),
                    rs.getTimestamp("enrolled_at").toInstant()))
            .list();
        return new EnrollmentPage(totalEnrolled, totalCapacity, page, size, rows);
    }

    @Override
    public List<TableOccupancy> occupancy(Long electionId, String municipalityCode) {
        return jdbc.sql("""
                SELECT s.municipality_code, s.center_code, s.center_name, s.table_code, s.capacity, s.occupied
                FROM padron.table_seats s
                WHERE s.election_id = :electionId
                  AND (CAST(:municipalityCode AS text) IS NULL OR s.municipality_code = :municipalityCode)
                ORDER BY s.municipality_code, s.center_code, s.table_code
                """)
            .param("electionId", electionId)
            .param("municipalityCode", municipalityCode)
            .query((rs, row) -> new TableOccupancy(rs.getString("municipality_code"), rs.getString("center_code"),
                    rs.getString("center_name"), rs.getString("table_code"), rs.getInt("capacity"),
                    rs.getInt("occupied"), rs.getInt("capacity") - rs.getInt("occupied")))
            .list();
    }

    private static StatementSpec withFilter(StatementSpec statement, Long electionId, EnrollmentFilter filter) {
        return statement
            .param("electionId", electionId)
            .param("departmentCode", filter.departmentCode())
            .param("municipalityCode", filter.municipalityCode())
            .param("centerCode", upper(filter.centerCode()))
            .param("tableCode", upper(filter.tableCode()));
    }

    private static String upper(String code) {
        return code == null ? null : code.strip().toUpperCase(Locale.ROOT);
    }
}
