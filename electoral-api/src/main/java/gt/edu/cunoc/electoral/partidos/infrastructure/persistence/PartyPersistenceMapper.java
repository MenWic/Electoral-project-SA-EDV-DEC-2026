package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.ReviewProcess;
import gt.edu.cunoc.electoral.shared.values.Cui;

// Traduce la fila sin trasladar dependencias de JPA al dominio
final class PartyPersistenceMapper {
    private PartyPersistenceMapper() { }

    static PartyJpaEntity toEntity(Party item) {
        return new PartyJpaEntity(item.id(), item.electionId(), item.name(), item.acronym(), item.phone(),
                item.representativeAccountId(), item.representativeCui().value(), item.logoFileId(),
                item.legalDocumentFileId(), item.review().status());
    }

    static Party toDomain(PartyJpaEntity row) {
        return new Party(row.getId(), row.getElectionId(), row.getName(), row.getAcronym(), row.getPhone(),
                row.getRepresentativeAccountId(), new Cui(row.getRepresentativeCui()), row.getLogoFileId(),
                row.getLegalDocumentFileId(), new ReviewProcess(row.getStatus()));
    }
}
