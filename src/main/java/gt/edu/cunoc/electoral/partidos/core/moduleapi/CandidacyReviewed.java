package gt.edu.cunoc.electoral.partidos.core.moduleapi;

// Decisión sobre la candidatura para notifications.
public record CandidacyReviewed(Long candidacyId, Long representativeAccountId, String candidateNames, String
        position, String newStatus, String reason) { }
