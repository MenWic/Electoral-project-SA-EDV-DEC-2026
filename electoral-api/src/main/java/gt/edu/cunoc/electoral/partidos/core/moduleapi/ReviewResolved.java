package gt.edu.cunoc.electoral.partidos.core.moduleapi;

import gt.edu.cunoc.electoral.shared.messaging.OutgoingEvent;

// Resultado de revisar un partido o una candidatura; avisa a su representante. Un partido no tiene cargo
public record ReviewResolved(String requestType, Long requestId, Long representativeAccountId, String subjectName,
        String position, String newStatus, String reason) implements OutgoingEvent {

    public static ReviewResolved ofParty(Long partyId, Long representativeAccountId, String partyName,
            String newStatus, String reason) {
        return new ReviewResolved("PARTY", partyId, representativeAccountId, partyName, null, newStatus, reason);
    }

    public static ReviewResolved ofCandidacy(Long candidacyId, Long representativeAccountId, String candidateNames,
            String position, String newStatus, String reason) {
        return new ReviewResolved("CANDIDACY", candidacyId, representativeAccountId, candidateNames, position,
                newStatus, reason);
    }

    @Override
    public String type() {
        return "RevisionResuelta";
    }
}
