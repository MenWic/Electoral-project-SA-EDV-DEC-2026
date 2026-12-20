package gt.edu.cunoc.electoral.elections.core.moduleapi;

import java.time.Instant;

// Lo que elections publica de una elección. resultsPublication es nulo antes del cierre.
public record ElectionSummary(Long id, String code, String name, String status, Instant enrollmentDeadline,
        Instant startsAt, Instant closesAt, ResultsPublication resultsPublication) {
}
