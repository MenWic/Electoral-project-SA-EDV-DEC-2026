package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.domain.SagaStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;

// Fila de una SAGA de empadronamiento con sus pasos
@Entity
@Table(name = "enrollment_sagas", schema = "padron")
@Getter
class EnrollmentSagaJpaEntity {
    @Id
    private UUID id;

    @Column(name = "election_id", nullable = false, updatable = false)
    private Long electionId;

    @Column(name = "citizen_account_id", nullable = false, updatable = false)
    private Long citizenAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SagaStatus status;

    @Column(name = "failure_reason")
    private String failureReason;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @ElementCollection
    @CollectionTable(name = "enrollment_saga_steps", schema = "padron", joinColumns = @JoinColumn(name = "saga_id"))
    @OrderColumn(name = "position")
    private List<SagaStepEmbeddable> steps = new ArrayList<>();

    protected EnrollmentSagaJpaEntity() { }

    EnrollmentSagaJpaEntity(UUID id, Long electionId, Long citizenAccountId, SagaStatus status, String failureReason,
            Instant startedAt, Instant expiresAt, List<SagaStepEmbeddable> steps) {
        this.id = id;
        this.electionId = electionId;
        this.citizenAccountId = citizenAccountId;
        this.status = status;
        this.failureReason = failureReason;
        this.startedAt = startedAt;
        this.expiresAt = expiresAt;
        this.steps = new ArrayList<>(steps);
    }
}
