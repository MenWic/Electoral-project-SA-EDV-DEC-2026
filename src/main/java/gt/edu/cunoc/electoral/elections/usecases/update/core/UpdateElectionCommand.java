package gt.edu.cunoc.electoral.elections.usecases.update.core;

import java.time.Instant;

public record UpdateElectionCommand(String code, String name, Instant partyDeadline, Instant candidacyDeadline,
        Instant enrollmentDeadline, Instant startsAt, Instant closesAt) {
}
