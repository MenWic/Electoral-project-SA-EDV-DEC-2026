package gt.edu.cunoc.electoral.partidos.core.moduleapi;

// Opción aprobada para preparar la papeleta.
public record ApprovedCandidacy(Long candidacyId, String position, String municipalityCode, String
        candidateNames, Long partyId, String partyName, String partyAcronym) { }
