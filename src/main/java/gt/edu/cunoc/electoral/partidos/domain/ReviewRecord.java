package gt.edu.cunoc.electoral.partidos.domain;

import java.time.Instant;

// Movimiento inmutable del historial.
public record ReviewRecord(ReviewStatus fromStatus, ReviewStatus toStatus, String reason, Long performedBy,
        Instant performedAt) { }
