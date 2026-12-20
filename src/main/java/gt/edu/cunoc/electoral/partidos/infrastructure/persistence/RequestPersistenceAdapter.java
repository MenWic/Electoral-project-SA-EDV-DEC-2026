package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.core.exception.DuplicateRequestException;
import gt.edu.cunoc.electoral.partidos.core.exception.RequestNotFoundException;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IStoredFileRepository;
import gt.edu.cunoc.electoral.partidos.domain.Candidacy;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.partidos.domain.StoredFile;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Escrituras y control de carreras mediante las restricciones de PostgreSQL.
@Component
class RequestPersistenceAdapter implements IPartyRepository, ICandidacyRepository,
        IReviewRecordRepository, IStoredFileRepository {
    private final JdbcClient jdbc;
    private final PartyJpaRepository parties;
    private final CandidacyJpaRepository candidates;
    private final ReviewRecordJpaRepository reviews;
    private final StoredFileJpaRepository files;

    RequestPersistenceAdapter(JdbcClient jdbc, PartyJpaRepository parties, CandidacyJpaRepository candidates,
            ReviewRecordJpaRepository reviews, StoredFileJpaRepository files) {
        this.jdbc = jdbc;
        this.parties = parties;
        this.candidates = candidates;
        this.reviews = reviews;
        this.files = files;
    }

    @Override
    public Long candidateElection(Long id) {
        return jdbc.sql("SELECT election_id FROM partidos.candidacies WHERE id=:id").param("id", id)
                .query(Long.class).optional().orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public Long partyElection(Long id) {
        return jdbc.sql("SELECT election_id FROM partidos.parties WHERE id=:id").param("id", id)
                .query(Long.class).optional().orElseThrow(RequestNotFoundException::new);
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
    public Optional<Party> active(Long electionId, Long representative) {
        return parties.findByElectionIdAndRepresentativeAccountIdAndStatusNot(
                electionId, representative, ReviewStatus.RECHAZADO).map(PartyPersistenceMapper::toDomain);
    }

    @Override
    public Party save(Party party) {
        try {
            return PartyPersistenceMapper.toDomain(parties.saveAndFlush(PartyPersistenceMapper.toEntity(party)));
        } catch (DataIntegrityViolationException failure) {
            throw translate(failure);
        }
    }

    @Override
    public Candidacy getCandidate(Long id) {
        return candidates.findById(id).map(CandidacyPersistenceMapper::toDomain)
                .orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public Candidacy lockCandidate(Long id) {
        return candidates.lockById(id).map(CandidacyPersistenceMapper::toDomain)
                .orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public Candidacy save(Candidacy candidate) {
        try {
            return CandidacyPersistenceMapper.toDomain(
                    candidates.saveAndFlush(CandidacyPersistenceMapper.toEntity(candidate)));
        } catch (DataIntegrityViolationException failure) {
            throw translate(failure);
        }
    }

    private RuntimeException translate(DataIntegrityViolationException failure) {
        var messages = Map.of(
                "uk_parties_name", "Ya existe un partido activo con ese nombre.",
                "uk_parties_acronym", "Las siglas ya están en uso.",
                "uk_parties_representative", "Ya representa un partido activo.",
                "uk_candidacies_citizen", "El ciudadano ya tiene una candidatura activa.",
                "uk_candidacies_presidential", "El partido ya tiene candidatura presidencial.",
                "uk_candidacies_mayor", "El partido ya tiene candidatura en este municipio.");
        for (var entry : messages.entrySet()) {
            if (ConstraintNames.matches(failure, entry.getKey())) {
                return new DuplicateRequestException(entry.getValue());
            }
        }
        return failure;
    }

    @Override
    public void append(RequestType type, Long id, List<ReviewRecord> records) {
        reviews.saveAll(records.stream().map(r -> ReviewRecordPersistenceMapper.toEntity(type, id, r)).toList());
    }

    @Override
    public List<ReviewRecord> history(RequestType type, Long id) {
        return reviews.findByRequestTypeAndRequestIdOrderById(type, id).stream()
                .map(ReviewRecordPersistenceMapper::toDomain).toList();
    }

    @Override
    public StoredFile metadata(Long id) {
        return files.findById(id).map(StoredFilePersistenceMapper::toDomain)
                .orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public StoredFile save(StoredFile file) {
        return StoredFilePersistenceMapper.toDomain(files.save(StoredFilePersistenceMapper.toEntity(file)));
    }
}
