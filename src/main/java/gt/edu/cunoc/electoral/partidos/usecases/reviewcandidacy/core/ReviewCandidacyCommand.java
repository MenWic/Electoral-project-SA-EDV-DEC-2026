package gt.edu.cunoc.electoral.partidos.usecases.reviewcandidacy.core;

import gt.edu.cunoc.electoral.partidos.domain.Decision;

// Entrada de la operación ReviewCandidacy.
public record ReviewCandidacyCommand(Long id, Decision decision, String reason, Long reviewer) { }
