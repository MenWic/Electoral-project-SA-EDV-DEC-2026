package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.core.port.out.ITableOccupancyQueryRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancyFilter;
import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancySummary;
import gt.edu.cunoc.electoral.elections.core.readmodel.TablePlacement;
import gt.edu.cunoc.electoral.elections.domain.Codes;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Lecturas de ocupación con SQL propio: cada mesa junto a su centro, o los totales de un territorio
// CAST para que PostgreSQL conozca el tipo del filtro aunque sea null
@Component
class TableOccupancyQueryJdbcAdapter implements ITableOccupancyQueryRepository {
    private static final String TABLES = """
            SELECT t.id AS table_id, t.code AS table_code, c.code AS center_code, c.name AS center_name,
                   c.address AS center_address, c.department_code, c.municipality_code, t.capacity, t.occupied
            FROM elections.voting_tables t
            JOIN elections.voting_centers c ON c.id = t.center_id
            """;

    private final JdbcClient jdbc;

    TableOccupancyQueryJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<TablePlacement> tablesIn(Long electionId, String municipalityCode) {
        return jdbc.sql(TABLES + """
                WHERE c.election_id = :electionId
                  AND (CAST(:municipalityCode AS text) IS NULL OR c.municipality_code = :municipalityCode)
                ORDER BY c.municipality_code, c.code, t.code
                """)
            .param("electionId", electionId)
            .param("municipalityCode", municipalityCode)
            .query(TablePlacement.class)
            .list();
    }

    @Override
    public Optional<TablePlacement> findTable(Long tableId) {
        return jdbc.sql(TABLES + "WHERE t.id = :tableId")
            .param("tableId", tableId)
            .query(TablePlacement.class)
            .optional();
    }

    @Override
    public OccupancySummary summaryOf(Long electionId, OccupancyFilter filter) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(t.capacity), 0) AS capacity, COALESCE(SUM(t.occupied), 0) AS occupied
                FROM elections.voting_tables t
                JOIN elections.voting_centers c ON c.id = t.center_id
                WHERE c.election_id = :electionId
                  AND (CAST(:departmentCode AS text) IS NULL OR c.department_code = :departmentCode)
                  AND (CAST(:municipalityCode AS text) IS NULL OR c.municipality_code = :municipalityCode)
                  AND (CAST(:centerCode AS text) IS NULL OR c.code = :centerCode)
                  AND (CAST(:tableCode AS text) IS NULL OR t.code = :tableCode)
                """)
            .param("electionId", electionId)
            .param("departmentCode", filter.departmentCode())
            .param("municipalityCode", filter.municipalityCode())
            .param("centerCode", normalized(filter.centerCode()))
            .param("tableCode", normalized(filter.tableCode()))
            .query(OccupancySummary.class)
            .single();
    }

    private static String normalized(String code) {
        return code == null ? null : Codes.normalize(code);
    }
}
