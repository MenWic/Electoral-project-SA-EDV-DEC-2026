package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ElectionCalendar;

// Traduce entre el dominio y la entidad JPA (el calendario es un value object en el dominio).
final class ElectionPersistenceMapper {
    private ElectionPersistenceMapper() { }

    static ElectionJpaEntity toEntity(Election election) {
        ElectionCalendar calendar = election.getCalendar();
        return new ElectionJpaEntity(election.getId(), election.getCode(), election.getName(),
                election.getStatus(), calendar.partyDeadline(), calendar.candidacyDeadline(),
                calendar.enrollmentDeadline(), calendar.startsAt(), calendar.closesAt(),
                election.getPreliminaryPublishedAt());
    }

    static Election toDomain(ElectionJpaEntity entity) {
        ElectionCalendar calendar = new ElectionCalendar(entity.getPartyDeadline(), entity.getCandidacyDeadline(),
                entity.getEnrollmentDeadline(), entity.getStartsAt(), entity.getClosesAt());
        return new Election(entity.getId(), entity.getCode(), entity.getName(), calendar, entity.getStatus(),
                entity.getPreliminaryPublishedAt());
    }
}
