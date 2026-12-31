package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import gt.edu.cunoc.electoral.shared.values.Cui;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import java.time.Instant;
import java.time.LocalDate;

// Candidatura de un partido aprobado: guarda los datos del candidato verificados en RENAP
public record Candidacy(Long id, Long partyId, Long electionId, Position position, MunicipalityCode municipalityCode,
        Cui candidateCui, String candidateNames, LocalDate birthDate, Long photoFileId,
        Long legalDocumentFileId, ReviewProcess review) {

    // Se llama antes de subir archivos para fallar rápido y otra vez al crear o corregir
    public static void validate(Party party, Position position, MunicipalityCode municipalityCode, Candidate candidate,
            Instant electionStartsAt) {
        party.requireApproval();
        if (position == Position.ALCALDIA && municipalityCode == null) {
            throw new IneligibleException("La alcaldía requiere municipio.");
        }
        if (position == Position.PRESIDENCIA && municipalityCode != null) {
            throw new IneligibleException("La presidencia no lleva municipio.");
        }
        if (party.representativeCui().equals(candidate.cui())) {
            throw new IneligibleException("El representante no puede ser candidato de su partido.");
        }
        if (!candidate.enabled() || !GuatemalaTime.isAdultOn(candidate.birthDate(), electionStartsAt)) {
            throw new IneligibleException("El candidato debe estar habilitado y ser mayor de edad en la jornada.");
        }
    }

    public static Candidacy register(Party party, Position position, MunicipalityCode municipalityCode,
            Candidate candidate, Instant electionStartsAt, Long photoFileId, Long legalDocumentFileId, Instant at) {
        validate(party, position, municipalityCode, candidate, electionStartsAt);
        var review = new ReviewProcess(null);
        review.submit(party.representativeAccountId(), at);
        return new Candidacy(null, party.id(), party.electionId(), position, municipalityCode, candidate.cui(),
                candidate.names(), candidate.birthDate(), photoFileId, legalDocumentFileId, review);
    }

    public Candidacy correct(Party party, Position position, MunicipalityCode municipalityCode, Candidate candidate,
            Instant electionStartsAt, Long photoFileId, Long legalDocumentFileId, Instant at) {
        validate(party, position, municipalityCode, candidate, electionStartsAt);
        review.resubmit(party.representativeAccountId(), at);
        return new Candidacy(id, partyId, electionId, position, municipalityCode, candidate.cui(),
                candidate.names(), candidate.birthDate(), photoFileId, legalDocumentFileId, review);
    }
}
