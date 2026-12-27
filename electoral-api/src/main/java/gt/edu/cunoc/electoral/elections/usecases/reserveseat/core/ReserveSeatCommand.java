package gt.edu.cunoc.electoral.elections.usecases.reserveseat.core;

import java.util.UUID;

public record ReserveSeatCommand(UUID sagaId, Long electionId, String municipalityCode) {
}
