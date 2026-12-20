package gt.edu.cunoc.electoral.elections.usecases.create.core;

import java.time.Instant;

public record CreateElectionCommand(String code, String name, Instant partyDeadline, Instant candidacyDeadline,
        Instant enrollmentDeadline, Instant startsAt, Instant closesAt) {
}
