package gt.edu.cunoc.electoral.elections.domain;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class SeatReservationReleasedException extends ConflictException {
    public SeatReservationReleasedException() {
        super("La reserva ya fue liberada y no puede volver a usarse.");
    }
}
