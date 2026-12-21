package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.domain.ElectionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;

@Entity
@Table(name = "elections", schema = "elections")
@Getter
class ElectionJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20, updatable = false)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ElectionStatus status;

    @Column(name = "party_deadline", nullable = false)
    private Instant partyDeadline;

    @Column(name = "candidacy_deadline", nullable = false)
    private Instant candidacyDeadline;

    @Column(name = "enrollment_deadline", nullable = false)
    private Instant enrollmentDeadline;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "closes_at", nullable = false)
    private Instant closesAt;

    @Column(name = "preliminary_published_at")
    private Instant preliminaryPublishedAt;

    protected ElectionJpaEntity() { }

    ElectionJpaEntity(Long id, String code, String name, ElectionStatus status, Instant partyDeadline,
            Instant candidacyDeadline, Instant enrollmentDeadline, Instant startsAt, Instant closesAt,
            Instant preliminaryPublishedAt) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.status = status;
        this.partyDeadline = partyDeadline;
        this.candidacyDeadline = candidacyDeadline;
        this.enrollmentDeadline = enrollmentDeadline;
        this.startsAt = startsAt;
        this.closesAt = closesAt;
        this.preliminaryPublishedAt = preliminaryPublishedAt;
    }
}
