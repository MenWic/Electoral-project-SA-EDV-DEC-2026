package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.domain.Candidacy;
import gt.edu.cunoc.electoral.partidos.domain.ReviewProcess;

// Traduce la fila sin trasladar dependencias de JPA al dominio.
final class CandidacyPersistenceMapper {
    private CandidacyPersistenceMapper() { }

    static CandidacyJpaEntity toEntity(Candidacy item) {
        return new CandidacyJpaEntity(item.id(), item.partyId(), item.electionId(), item.position(),
                item.municipalityCode(), item.candidateCui(), item.candidateNames(), item.birthDate(),
                item.photoFileId(), item.legalDocumentFileId(), item.review().status());
    }

    static Candidacy toDomain(CandidacyJpaEntity row) {
        return new Candidacy(row.getId(), row.getPartyId(), row.getElectionId(), row.getPosition(),
                row.getMunicipalityCode(), row.getCandidateCui(), row.getCandidateNames(), row.getBirthDate(),
                row.getPhotoFileId(), row.getLegalDocumentFileId(), new ReviewProcess(row.getStatus()));
    }
}
