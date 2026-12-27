package gt.edu.cunoc.electoral.elections.core.port.out;

import gt.edu.cunoc.electoral.elections.domain.SeatReservation;
import java.util.Optional;
import java.util.UUID;

public interface ISeatReservationRepository {

    // Falso si esa SAGA ya tiene su fila. Si otra transacción la está guardando, espera a que termine
    boolean insertIfAbsent(SeatReservation reservation);

    Optional<SeatReservation> findBySagaId(UUID sagaId);

    // FOR UPDATE: dos liberaciones de la misma SAGA pasan de una en una
    Optional<SeatReservation> findBySagaIdForUpdate(UUID sagaId);

    void updateStatus(SeatReservation reservation);
}
