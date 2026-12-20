package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.core.port.out.ITableSeatRepository;
import gt.edu.cunoc.electoral.padron.domain.TableSeat;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Lugares en mesa con SQL propio: la ocupación se decide en la base de datos con un UPDATE condicional,
// que bloquea la fila y vuelve a evaluar "occupied < capacity" sobre la versión confirmada.
@Component
class TableSeatJdbcAdapter implements ITableSeatRepository {
    private final JdbcClient jdbc;

    TableSeatJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean existsFor(Long electionId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM padron.table_seats WHERE election_id = :electionId)")
            .param("electionId", electionId)
            .query(Boolean.class)
            .single();
    }

    @Override
    public void insertMissing(List<TableSeat> seats) {
        seats.forEach(seat -> jdbc.sql("""
                INSERT INTO padron.table_seats (election_id, table_id, table_code, center_id, center_code,
                    center_name, center_address, department_code, municipality_code, capacity)
                VALUES (:electionId, :tableId, :tableCode, :centerId, :centerCode, :centerName, :centerAddress,
                    :departmentCode, :municipalityCode, :capacity)
                ON CONFLICT ON CONSTRAINT uk_table_seats_table DO NOTHING
                """)
            .param("electionId", seat.electionId())
            .param("tableId", seat.tableId())
            .param("tableCode", seat.tableCode())
            .param("centerId", seat.centerId())
            .param("centerCode", seat.centerCode())
            .param("centerName", seat.centerName())
            .param("centerAddress", seat.centerAddress())
            .param("departmentCode", seat.departmentCode())
            .param("municipalityCode", seat.municipalityCode())
            .param("capacity", seat.capacity())
            .update());
    }

    @Override
    public boolean existsIn(Long electionId, String municipalityCode) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM padron.table_seats
                               WHERE election_id = :electionId AND municipality_code = :municipalityCode)
                """)
            .param("electionId", electionId)
            .param("municipalityCode", municipalityCode)
            .query(Boolean.class)
            .single();
    }

    @Override
    public List<TableSeat> withRoomIn(Long electionId, String municipalityCode) {
        return jdbc.sql("""
                SELECT * FROM padron.table_seats
                WHERE election_id = :electionId AND municipality_code = :municipalityCode
                  AND occupied < capacity
                ORDER BY capacity - occupied DESC, center_code, table_code
                """)
            .param("electionId", electionId)
            .param("municipalityCode", municipalityCode)
            .query(TableSeatJdbcAdapter::toSeat)
            .list();
    }

    @Override
    public boolean occupy(Long seatId) {
        return jdbc.sql("UPDATE padron.table_seats SET occupied = occupied + 1 WHERE id = :id AND occupied < capacity")
            .param("id", seatId)
            .update() == 1;
    }

    private static TableSeat toSeat(ResultSet rs, int row) throws SQLException {
        return new TableSeat(rs.getLong("id"), rs.getLong("election_id"), rs.getLong("table_id"),
                rs.getString("table_code"), rs.getLong("center_id"), rs.getString("center_code"),
                rs.getString("center_name"), rs.getString("center_address"), rs.getString("department_code"),
                rs.getString("municipality_code"), rs.getInt("capacity"), rs.getInt("occupied"));
    }
}
