package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.core.exception.ElectionCodeAlreadyTakenException;
import gt.edu.cunoc.electoral.elections.core.exception.UnpublishedElectionExistsException;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.domain.Codes;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ElectionStatus;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

// Adaptador de salida: implementa el repositorio de elecciones con Spring Data JPA
@Component
class ElectionPersistenceAdapter implements IElectionRepository {
    private final ElectionJpaRepository elections;

    ElectionPersistenceAdapter(ElectionJpaRepository elections) {
        this.elections = elections;
    }

    @Override
    public Election save(Election election) {
        try {
            return ElectionPersistenceMapper.toDomain(
                    elections.saveAndFlush(ElectionPersistenceMapper.toEntity(election)));
        } catch (DataIntegrityViolationException violation) {
            // La carrera entre dos altas la resuelve la base de datos; aquí solo se traduce
            if (ConstraintNames.matches(violation, "uk_elections_code")) {
                throw new ElectionCodeAlreadyTakenException(election.getCode());
            }
            if (ConstraintNames.matches(violation, "uk_elections_single_live")) {
                throw new UnpublishedElectionExistsException();
            }
            throw violation;
        }
    }

    @Override
    public Optional<Election> findById(Long id) {
        return elections.findById(id).map(ElectionPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Election> findByCode(String code) {
        return elections.findByCode(Codes.normalize(code)).map(ElectionPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Election> findByIdForShare(Long id) {
        return elections.findByIdForShare(id).map(ElectionPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Election> findByIdForUpdate(Long id) {
        return elections.findByIdForUpdate(id).map(ElectionPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Election> findByCodeForUpdate(String code) {
        return elections.findByCodeForUpdate(Codes.normalize(code)).map(ElectionPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsUnpublished() {
        return elections.existsByStatusNot(ElectionStatus.PUBLICADA);
    }

    @Override
    public List<Election> findAllNewestFirst() {
        return elections.findAllByOrderByIdDesc().stream().map(ElectionPersistenceMapper::toDomain).toList();
    }
}
