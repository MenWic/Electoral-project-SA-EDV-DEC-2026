package gt.edu.cunoc.electoral.partidos.usecases.reviewparty.core;

import gt.edu.cunoc.electoral.partidos.domain.Decision;

public record ReviewPartyCommand(Long partyId, Decision decision, String reason, Long reviewerAccountId) { }
