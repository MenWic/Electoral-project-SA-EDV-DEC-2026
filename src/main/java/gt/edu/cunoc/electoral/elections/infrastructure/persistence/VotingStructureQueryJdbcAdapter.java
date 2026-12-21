package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.core.moduleapi.IVotingStructureLookup;
import gt.edu.cunoc.electoral.elections.core.moduleapi.TableSnapshot;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingStructureQueryRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.CenterStructure;
import gt.edu.cunoc.electoral.elections.core.readmodel.CenterStructure.TableCapacity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Adaptador de lectura con SQL propio: JdbcClient y parámetros con nombre (nunca texto concatenado)
@Component
class VotingStructureQueryJdbcAdapter implements IVotingStructureLookup, IVotingStructureQueryRepository {
    private final JdbcClient jdbc;

    VotingStructureQueryJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean municipalityHasCenters(Long electionId, String municipalityCode) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM elections.voting_centers
                               WHERE election_id = :electionId AND municipality_code = :municipalityCode)
                """)
            .param("electionId", electionId)
            .param("municipalityCode", municipalityCode)
            .query(Boolean.class)
            .single();
    }

    @Override
    public List<TableSnapshot> tablesOf(Long electionId) {
        return jdbc.sql("""
                SELECT t.id AS table_id, t.code AS table_code, t.capacity, c.id AS center_id,
                       c.code AS center_code, c.name AS center_name, c.address AS center_address, c.department_code,
                       c.municipality_code
                FROM elections.voting_tables t
                JOIN elections.voting_centers c ON c.id = t.center_id
                WHERE c.election_id = :electionId
                ORDER BY c.code, t.code
                """)
            .param("electionId", electionId)
            .query((rs, row) -> new TableSnapshot(rs.getLong("table_id"), rs.getString("table_code"),
                    rs.getInt("capacity"), rs.getLong("center_id"), rs.getString("center_code"),
                    rs.getString("center_name"), rs.getString("center_address"), rs.getString("department_code"),
                    rs.getString("municipality_code")))
            .list();
    }

    @Override
    public List<CenterStructure> structureOf(Long electionId) {
        var rows = jdbc.sql("""
                SELECT c.code, c.name, c.address, c.department_code, c.municipality_code,
                       t.code AS table_code, t.capacity
                FROM elections.voting_centers c
                LEFT JOIN elections.voting_tables t ON t.center_id = c.id
                WHERE c.election_id = :electionId
                ORDER BY c.code, t.code
                """)
            .param("electionId", electionId)
            .query((rs, row) -> new StructureRow(rs.getString("code"), rs.getString("name"),
                    rs.getString("address"), rs.getString("department_code"), rs.getString("municipality_code"),
                    rs.getString("table_code"), rs.getInt("capacity")))
            .list();
        return group(rows);
    }

    private static List<CenterStructure> group(List<StructureRow> rows) {
        Map<String, List<StructureRow>> byCenter = new LinkedHashMap<>();
        rows.forEach(row -> byCenter.computeIfAbsent(row.code(), code -> new ArrayList<>()).add(row));
        return byCenter.values().stream().map(VotingStructureQueryJdbcAdapter::toCenter).toList();
    }

    private static CenterStructure toCenter(List<StructureRow> rows) {
        StructureRow first = rows.getFirst();
        List<TableCapacity> tables = rows.stream()
                .filter(row -> row.tableCode() != null)
                .map(row -> new TableCapacity(row.tableCode(), row.capacity()))
                .toList();
        int capacity = tables.stream().mapToInt(TableCapacity::capacity).sum();
        return new CenterStructure(first.code(), first.name(), first.address(), first.departmentCode(),
                first.municipalityCode(), capacity, tables);
    }

    private record StructureRow(String code, String name, String address, String departmentCode,
            String municipalityCode, String tableCode, int capacity) { }
}
