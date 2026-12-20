package gt.edu.cunoc.electoral.partidos.usecases.reviewparty.core;

import gt.edu.cunoc.electoral.partidos.domain.Decision;

// Entrada de la operación ReviewParty.
public record ReviewPartyCommand(Long id, Decision decision, String reason, Long reviewer) { }
