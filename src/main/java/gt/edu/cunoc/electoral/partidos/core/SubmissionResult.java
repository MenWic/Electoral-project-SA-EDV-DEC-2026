package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;

// Identificador y estado de la solicitud.
public record SubmissionResult(Long id, ReviewStatus status) { }
