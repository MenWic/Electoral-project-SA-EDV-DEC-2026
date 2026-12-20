package gt.edu.cunoc.electoral.partidos.core.readmodel;

// Ficha pública de una candidatura, sin CUI ni fecha de nacimiento
public record CandidacyView(Long id, Long partyId, String candidateNames, String position, String
        municipalityCode, String status) { }
