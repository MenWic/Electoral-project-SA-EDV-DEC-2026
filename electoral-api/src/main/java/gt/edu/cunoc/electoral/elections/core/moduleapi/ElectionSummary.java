package gt.edu.cunoc.electoral.elections.core.moduleapi;

import java.time.Instant;

// Lo que elections publica de una elección.
public record ElectionSummary(Long id, String code, Instant startsAt) {
}
