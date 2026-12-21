package gt.edu.cunoc.electoral.partidos.usecases.reviewcandidacy.core;

import gt.edu.cunoc.electoral.partidos.domain.Decision;

public record ReviewCandidacyCommand(Long candidacyId, Decision decision, String reason, Long reviewerAccountId) { }
