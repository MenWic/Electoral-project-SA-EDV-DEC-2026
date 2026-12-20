package gt.edu.cunoc.electoral.partidos.core.readmodel;

// Proyección sin CUI ni fecha de nacimiento.
public record CandidateView(Long id, Long partyId, String candidateNames, String position, String
        municipalityCode, String status) { }
