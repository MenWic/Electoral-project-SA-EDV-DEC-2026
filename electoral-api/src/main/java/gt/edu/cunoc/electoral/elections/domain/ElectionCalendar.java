package gt.edu.cunoc.electoral.elections.domain;

import java.time.Instant;
import java.util.Objects;

// Plazos de la elección, siempre en este orden: partidos < candidaturas < empadronamiento <= inicio < cierre
public record ElectionCalendar(Instant partyDeadline, Instant candidacyDeadline, Instant enrollmentDeadline,
        Instant startsAt, Instant closesAt) {

    public ElectionCalendar {
        Objects.requireNonNull(partyDeadline, "partyDeadline");
        Objects.requireNonNull(candidacyDeadline, "candidacyDeadline");
        Objects.requireNonNull(enrollmentDeadline, "enrollmentDeadline");
        Objects.requireNonNull(startsAt, "startsAt");
        Objects.requireNonNull(closesAt, "closesAt");
        boolean ordered = partyDeadline.isBefore(candidacyDeadline)
                && candidacyDeadline.isBefore(enrollmentDeadline)
                && !enrollmentDeadline.isAfter(startsAt)
                && startsAt.isBefore(closesAt);
        if (!ordered) {
            throw new InvalidElectionCalendarException();
        }
    }
}
