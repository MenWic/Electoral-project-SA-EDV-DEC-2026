package gt.edu.cunoc.electoral.padron.domain;

import java.time.Instant;

// Copia de una elección ya programada, con lo que el empadronamiento necesita. Llega por EleccionProgramada
// electoral-api revalida fase y plazo al reservar y su respuesta manda
public record ElectionCopy(Long electionId, String code, Instant enrollmentDeadline, Instant startsAt) {

    public void requireEnrollmentOpen(Instant now) {
        if (!now.isBefore(enrollmentDeadline)) {
            throw new EnrollmentClosedException();
        }
    }
}
