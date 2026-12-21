package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.core.exception.DuplicateRequestException;
import gt.edu.cunoc.electoral.partidos.core.exception.RequestNotFoundException;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

// Adaptador de salida: partidos con JPA; las restricciones únicas cubren las carreras entre solicitudes
@Component
class PartyPersistenceAdapter implements IPartyRepository {
    private final PartyJpaRepository parties;

    PartyPersistenceAdapter(PartyJpaRepository parties) {
        this.parties = parties;
    }

    @Override
    public Long electionOf(Long partyId) {
        return parties.findById(partyId).map(PartyJpaEntity::getElectionId)
                .orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public Party get(Long id) {
        return parties.findById(id).map(PartyPersistenceMapper::toDomain).orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public Party lock(Long id) {
        return parties.lockById(id).map(PartyPersistenceMapper::toDomain).orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public Optional<Party> findActiveByRepresentative(Long electionId, Long representativeAccountId) {
        return parties.findByElectionIdAndRepresentativeAccountIdAndStatusNot(
                electionId, representativeAccountId, ReviewStatus.RECHAZADO).map(PartyPersistenceMapper::toDomain);
    }

    @Override
    public Party save(Party party) {
        try {
            return PartyPersistenceMapper.toDomain(parties.saveAndFlush(PartyPersistenceMapper.toEntity(party)));
        } catch (DataIntegrityViolationException failure) {
            throw translate(failure);
        }
    }

    private RuntimeException translate(DataIntegrityViolationException failure) {
        if (ConstraintNames.matches(failure, "uk_parties_name")) {
            return new DuplicateRequestException("Ya existe un partido activo con ese nombre.");
        }
        if (ConstraintNames.matches(failure, "uk_parties_acronym")) {
            return new DuplicateRequestException("Las siglas ya están en uso.");
        }
        if (ConstraintNames.matches(failure, "uk_parties_representative")) {
            return new DuplicateRequestException("Ya representa un partido activo.");
        }
        return failure;
    }
}
