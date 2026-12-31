package gt.edu.cunoc.electoral.elections.core.moduleapi;

// Candidatura aprobada, tal como queda en la papeleta. ALCALDIA lleva municipio y PRESIDENCIA no
public record ApprovedCandidacy(Long candidacyId, String position, String municipalityCode, String candidateNames,
        String partyName, String partyAcronym) { }
