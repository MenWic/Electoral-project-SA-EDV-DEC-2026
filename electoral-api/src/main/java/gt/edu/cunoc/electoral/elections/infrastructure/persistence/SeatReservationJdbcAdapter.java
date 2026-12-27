package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.core.port.out.ISeatReservationRepository;
import gt.edu.cunoc.electoral.elections.domain.SeatReservation;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Reservas con SQL propio: ON CONFLICT resuelve en la base dos llegadas simultáneas de la misma SAGA
@Component
class SeatReservationJdbcAdapter implements ISeatReservationRepository {
    private static final String BY_SAGA_ID = """
            SELECT saga_id, table_id, status FROM elections.seat_reservations WHERE saga_id = :sagaId
            """;

    private final JdbcClient jdbc;

    SeatReservationJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean insertIfAbsent(SeatReservation reservation) {
        return jdbc.sql("""
                INSERT INTO elections.seat_reservations (saga_id, table_id, status)
                VALUES (:sagaId, :tableId, :status)
                ON CONFLICT ON CONSTRAINT pk_seat_reservations DO NOTHING
                """)
            .param("sagaId", reservation.getSagaId())
            .param("tableId", reservation.getTableId())
            .param("status", reservation.getStatus().name())
            .update() == 1;
    }

    @Override
    public Optional<SeatReservation> findBySagaId(UUID sagaId) {
        return find(BY_SAGA_ID, sagaId);
    }

    @Override
    public Optional<SeatReservation> findBySagaIdForUpdate(UUID sagaId) {
        return find(BY_SAGA_ID + "FOR UPDATE", sagaId);
    }

    @Override
    public void updateStatus(SeatReservation reservation) {
        jdbc.sql("UPDATE elections.seat_reservations SET status = :status WHERE saga_id = :sagaId")
            .param("status", reservation.getStatus().name())
            .param("sagaId", reservation.getSagaId())
            .update();
    }

    private Optional<SeatReservation> find(String query, UUID sagaId) {
        return jdbc.sql(query)
            .param("sagaId", sagaId)
            .query(SeatReservation.class)
            .optional();
    }
}
