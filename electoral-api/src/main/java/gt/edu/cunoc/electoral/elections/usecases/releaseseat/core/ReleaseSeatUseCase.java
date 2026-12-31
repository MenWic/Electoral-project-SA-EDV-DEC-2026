package gt.edu.cunoc.electoral.elections.usecases.releaseseat.core;

import gt.edu.cunoc.electoral.elections.core.exception.VotingTableNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.ISeatReservationRepository;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingTableRepository;
import gt.edu.cunoc.electoral.elections.domain.SeatReservation;
import gt.edu.cunoc.electoral.elections.domain.VotingTable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "liberar un lugar": compensa una reserva. Se acepta en cualquier fase, porque una compensación
// rechazada por el plazo dejaría el lugar perdido
@Service
@Slf4j
public class ReleaseSeatUseCase {
    private final ISeatReservationRepository reservations;
    private final IVotingTableRepository tables;

    public ReleaseSeatUseCase(ISeatReservationRepository reservations, IVotingTableRepository tables) {
        this.reservations = reservations;
        this.tables = tables;
    }

    @Transactional
    public void execute(ReleaseSeatCommand command) {
        // Si la reserva aún no llegó, queda la marca que la rechazará
        if (reservations.insertIfAbsent(SeatReservation.releasedBeforeArriving(command.sagaId()))) {
            log.info("Liberación anticipada de la SAGA {}: su reserva no había llegado", command.sagaId());
            return;
        }
        SeatReservation reservation = reservations.findBySagaIdForUpdate(command.sagaId()).orElseThrow();
        if (!reservation.release()) {
            return;
        }
        reservations.updateStatus(reservation);
        VotingTable table = tables.findByIdForUpdate(reservation.getTableId())
                .orElseThrow(VotingTableNotFoundException::new);
        table.release();
        tables.save(table);
        log.info("Lugar liberado en la mesa {} por la SAGA {}", table.getId(), command.sagaId());
    }
}
