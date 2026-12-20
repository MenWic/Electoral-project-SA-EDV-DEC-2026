package gt.edu.cunoc.electoral.elections.core.readmodel;

import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ElectionCalendar;
import java.time.Instant;

// Datos de una elección para mostrar: lo usan crear, editar, consultar y listar.
public record ElectionDetails(String code, String name, String status, Instant partyDeadline,
        Instant candidacyDeadline, Instant enrollmentDeadline, Instant startsAt, Instant closesAt,
        String resultsPublication) {

    public static ElectionDetails of(Election election) {
        ElectionCalendar calendar = election.getCalendar();
        var publication = election.publicationState();
        return new ElectionDetails(election.getCode(), election.getName(), election.getStatus().name(),
                calendar.partyDeadline(), calendar.candidacyDeadline(), calendar.enrollmentDeadline(),
                calendar.startsAt(), calendar.closesAt(), publication == null ? null : publication.name());
    }
}
