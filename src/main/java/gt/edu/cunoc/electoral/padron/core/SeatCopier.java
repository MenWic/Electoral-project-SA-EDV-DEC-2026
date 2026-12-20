package gt.edu.cunoc.electoral.padron.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.IVotingStructureLookup;
import gt.edu.cunoc.electoral.elections.core.moduleapi.TableSnapshot;
import gt.edu.cunoc.electoral.padron.core.port.out.ITableSeatRepository;
import gt.edu.cunoc.electoral.padron.domain.TableSeat;
import org.springframework.stereotype.Component;

// Copia congelada de las mesas de una elección programada. Idempotente: la usan la reacción a
// ElectionProgrammed y, como red de seguridad, el empadronamiento si la reacción se perdió.
@Component
public class SeatCopier {
    private final ITableSeatRepository seats;
    private final IVotingStructureLookup structure;

    SeatCopier(ITableSeatRepository seats, IVotingStructureLookup structure) {
        this.seats = seats;
        this.structure = structure;
    }

    public void ensureCopied(Long electionId) {
        if (seats.existsFor(electionId)) {
            return;
        }
        seats.insertMissing(structure.tablesOf(electionId).stream()
                .map(table -> toSeat(electionId, table))
                .toList());
    }

    private static TableSeat toSeat(Long electionId, TableSnapshot table) {
        return TableSeat.copyOf(electionId, table.tableId(), table.tableCode(), table.centerId(), table.centerCode(),
                table.centerName(), table.centerAddress(), table.departmentCode(), table.municipalityCode(),
                table.capacity());
    }
}
