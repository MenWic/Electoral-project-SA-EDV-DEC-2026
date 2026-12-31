package gt.edu.cunoc.electoral.padron.core.event;

import java.time.Instant;

// EleccionProgramada: solo los campos que usa el empadronamiento
public record ElectionProgrammed(Long electionId, String code, Instant enrollmentDeadline, Instant startsAt) {
}
