package gt.edu.cunoc.electoral.elections.usecases.reserveseat.core;

import gt.edu.cunoc.electoral.elections.core.exception.MunicipalityWithoutTablesException;
import gt.edu.cunoc.electoral.elections.core.exception.NoSeatsAvailableException;
import gt.edu.cunoc.electoral.elections.core.exception.VotingTableNotFoundException;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.port.out.ISeatReservationRepository;
import gt.edu.cunoc.electoral.elections.core.port.out.ITableOccupancyQueryRepository;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingTableRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.TablePlacement;
import gt.edu.cunoc.electoral.elections.domain.SeatReservation;
import gt.edu.cunoc.electoral.elections.domain.VotingTable;
import gt.edu.cunoc.electoral.elections.domain.VotingTableFullException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// Caso de uso "reservar un lugar" para una SAGA de empadronamiento. Prueba mesa por mesa, cada una en su propia
// transacción corta: nunca retiene dos mesas, así dos solicitudes no pueden esperarse entre sí
@Service
@Slf4j
public class ReserveSeatUseCase {
    private final IElectionGuard elections;
    private final ITableOccupancyQueryRepository occupancy;
    private final ISeatReservationRepository reservations;
    private final IVotingTableRepository tables;
    private final TransactionTemplate transactions;

    public ReserveSeatUseCase(IElectionGuard elections, ITableOccupancyQueryRepository occupancy,
            ISeatReservationRepository reservations, IVotingTableRepository tables,
            TransactionTemplate transactions) {
        this.elections = elections;
        this.occupancy = occupancy;
        this.reservations = reservations;
        this.tables = tables;
        this.transactions = transactions;
    }

    public ReserveSeatResult execute(ReserveSeatCommand command) {
        Optional<SeatReservation> previous = reservations.findBySagaId(command.sagaId());
        if (previous.isPresent()) {
            return assignedTo(previous.get());
        }
        elections.check(command.electionId(), ElectionOperation.ENROLL);
        List<TablePlacement> municipalityTables = occupancy.tablesIn(command.electionId(), command.municipalityCode());
        if (municipalityTables.isEmpty()) {
            throw new MunicipalityWithoutTablesException();
        }
        for (TablePlacement candidate : inTurnFor(command.sagaId(), municipalityTables)) {
            try {
                return transactions.execute(status -> reserveAt(candidate, command));
            } catch (VotingTableFullException full) {
                log.debug("La mesa {} se llenó entretanto, se prueba la siguiente", candidate.tableId());
            }
        }
        // El último lugar pudo ocuparlo esta misma solicitud, repetida
        return reservations.findBySagaId(command.sagaId())
                .map(this::assignedTo)
                .orElseThrow(NoSeatsAvailableException::new);
    }

    // Cada solicitud empieza por una mesa distinta: así las simultáneas se reparten en lugar de formar una sola fila
    private static List<TablePlacement> inTurnFor(UUID sagaId, List<TablePlacement> municipalityTables) {
        List<TablePlacement> candidates = new ArrayList<>(municipalityTables.stream()
                .filter(TablePlacement::hasFreeSeats)
                .toList());
        if (!candidates.isEmpty()) {
            Collections.rotate(candidates, -Math.floorMod(sagaId.hashCode(), candidates.size()));
        }
        return candidates;
    }

    private ReserveSeatResult reserveAt(TablePlacement candidate, ReserveSeatCommand command) {
        elections.lockAndCheck(command.electionId(), ElectionOperation.ENROLL);
        if (!reservations.insertIfAbsent(SeatReservation.reserve(command.sagaId(), candidate.tableId()))) {
            return assignedTo(reservations.findBySagaId(command.sagaId()).orElseThrow());
        }
        VotingTable table = tables.findByIdForUpdate(candidate.tableId())
                .orElseThrow(VotingTableNotFoundException::new);
        table.reserve();
        tables.save(table);
        log.info("Lugar reservado en la mesa {} para la SAGA {}", candidate.tableId(), command.sagaId());
        return toResult(candidate);
    }

    private ReserveSeatResult assignedTo(SeatReservation reservation) {
        return occupancy.findTable(reservation.reservedTableId())
                .map(ReserveSeatUseCase::toResult)
                .orElseThrow(VotingTableNotFoundException::new);
    }

    private static ReserveSeatResult toResult(TablePlacement table) {
        return new ReserveSeatResult(table.tableId(), table.tableCode(), table.centerCode(), table.centerName(),
                table.centerAddress(), table.departmentCode(), table.municipalityCode());
    }
}
