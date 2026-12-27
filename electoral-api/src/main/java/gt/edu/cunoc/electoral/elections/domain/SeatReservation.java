package gt.edu.cunoc.electoral.elections.domain;

import java.util.UUID;

// Lugar apartado por una SAGA de empadronamiento. Una vez liberada no revive: así una reserva que llega tarde
// no deja un lugar ocupado sin dueño
public class SeatReservation {
    private final UUID sagaId;
    private final Long tableId;
    private SeatReservationStatus status;

    public SeatReservation(UUID sagaId, Long tableId, SeatReservationStatus status) {
        this.sagaId = sagaId;
        this.tableId = tableId;
        this.status = status;
    }

    public static SeatReservation reserve(UUID sagaId, Long tableId) {
        return new SeatReservation(sagaId, tableId, SeatReservationStatus.RESERVADA);
    }

    public static SeatReservation releasedBeforeArriving(UUID sagaId) {
        return new SeatReservation(sagaId, null, SeatReservationStatus.LIBERADA);
    }

    public Long reservedTableId() {
        if (status == SeatReservationStatus.LIBERADA) {
            throw new SeatReservationReleasedException();
        }
        return tableId;
    }

    // Verdadero solo la primera vez: repetir la liberación no debe devolver otro lugar
    public boolean release() {
        if (status == SeatReservationStatus.LIBERADA) {
            return false;
        }
        status = SeatReservationStatus.LIBERADA;
        return true;
    }

    public UUID getSagaId() { return sagaId; }
    public Long getTableId() { return tableId; }
    public SeatReservationStatus getStatus() { return status; }
}
