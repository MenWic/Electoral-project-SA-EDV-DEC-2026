package gt.edu.cunoc.electoral.partidos.core.moduleapi;

// Decisión sobre el partido para notifications.
public record PartyReviewed(Long partyId, Long representativeAccountId, String partyName, String newStatus,
        String reason) { }
