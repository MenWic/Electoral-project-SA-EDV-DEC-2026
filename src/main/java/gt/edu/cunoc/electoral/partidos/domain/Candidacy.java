package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.partidos.core.exception.IneligibleException;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import java.time.Instant;
import java.time.LocalDate;

// Candidatura con fotografía de los datos verificados al presentar o corregir.
public record Candidacy(Long id, Long partyId, Long electionId, Position position, String municipalityCode,
        String candidateCui, String candidateNames, LocalDate birthDate, Long photoFileId, Long
        legalDocumentFileId, ReviewProcess review) {
    public static void validate(Party party, Position position, String municipality, String cui,
            boolean enabled, LocalDate birth, Instant startsAt) {
        party.requireApproval();
        if ((position == Position.ALCALDIA) != (municipality != null)) {
            throw new IneligibleException("Solo la alcaldía requiere municipio.");
        }
        if (party.representativeCui().equals(cui)) {
            throw new IneligibleException("El representante no puede ser candidato de su partido.");
        }
        if (!enabled || !GuatemalaTime.isAdultOn(birth, startsAt)) {
            throw new IneligibleException("El candidato debe estar habilitado y ser mayor de edad en la jornada.");
        }
    }

    public static Candidacy register(Party party, Position position, String municipality, String cui,
            String names, LocalDate birth, boolean enabled, Instant startsAt, Long photo, Long legal, Instant at) {
        validate(party, position, municipality, cui, enabled, birth, startsAt);
        var process = new ReviewProcess(null);
        process.submit(party.representativeAccountId(), at);
        return new Candidacy(null, party.id(), party.electionId(), position, municipality, cui,
                names, birth, photo, legal, process);
    }

    public Candidacy correct(Party party, Position position, String municipality, String cui, String names,
            LocalDate birth, boolean enabled, Instant startsAt, Long photo, Long legal, Instant at) {
        validate(party, position, municipality, cui, enabled, birth, startsAt);
        review.resubmit(party.representativeAccountId(), at);
        return new Candidacy(id, partyId, electionId, position, municipality, cui, names, birth, photo, legal, review);
    }
}
