package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.core.exception.DuplicateRequestException;
import gt.edu.cunoc.electoral.partidos.core.exception.RequestNotFoundException;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.domain.Candidacy;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

// Adaptador de salida: candidaturas con JPA; las restricciones únicas cubren las carreras entre solicitudes
@Component
class CandidacyPersistenceAdapter implements ICandidacyRepository {
    private final CandidacyJpaRepository candidacies;

    CandidacyPersistenceAdapter(CandidacyJpaRepository candidacies) {
        this.candidacies = candidacies;
    }

    @Override
    public Long electionOf(Long candidacyId) {
        return candidacies.findById(candidacyId).map(CandidacyJpaEntity::getElectionId)
                .orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public Candidacy get(Long id) {
        return candidacies.findById(id).map(CandidacyPersistenceMapper::toDomain)
                .orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public Candidacy lock(Long id) {
        return candidacies.lockById(id).map(CandidacyPersistenceMapper::toDomain)
                .orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public Candidacy save(Candidacy candidacy) {
        try {
            return CandidacyPersistenceMapper.toDomain(
                    candidacies.saveAndFlush(CandidacyPersistenceMapper.toEntity(candidacy)));
        } catch (DataIntegrityViolationException failure) {
            throw translate(failure);
        }
    }

    private RuntimeException translate(DataIntegrityViolationException failure) {
        if (ConstraintNames.matches(failure, "uk_candidacies_citizen")) {
            return new DuplicateRequestException("El ciudadano ya tiene una candidatura activa.");
        }
        if (ConstraintNames.matches(failure, "uk_candidacies_presidential")) {
            return new DuplicateRequestException("El partido ya tiene candidatura presidencial.");
        }
        if (ConstraintNames.matches(failure, "uk_candidacies_mayor")) {
            return new DuplicateRequestException("El partido ya tiene candidatura en este municipio.");
        }
        return failure;
    }
}
