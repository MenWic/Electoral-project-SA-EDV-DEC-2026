package gt.edu.cunoc.electoral.partidos.core.readmodel;

import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;

// Resultado de presentar, corregir o revisar una solicitud
public record RequestStatus(Long id, ReviewStatus status) { }
