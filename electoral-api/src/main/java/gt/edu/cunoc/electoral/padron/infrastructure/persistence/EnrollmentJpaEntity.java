package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;

@Entity
@Table(name = "enrollments", schema = "padron")
@Getter
class EnrollmentJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "election_id", nullable = false, updatable = false)
    private Long electionId;

    @Column(name = "citizen_account_id", nullable = false, updatable = false)
    private Long citizenAccountId;

    @Column(name = "citizen_cui", nullable = false, updatable = false, columnDefinition = "bpchar(13)")
    private String citizenCui;

    @Column(name = "municipality_code", nullable = false, updatable = false, columnDefinition = "bpchar(4)")
    private String municipalityCode;

    @Column(name = "enabled_verified", nullable = false, updatable = false)
    private boolean enabledVerified;

    @Column(name = "table_seat_id", nullable = false, updatable = false)
    private Long tableSeatId;

    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private Instant enrolledAt;

    protected EnrollmentJpaEntity() { }

    EnrollmentJpaEntity(Long id, Long electionId, Long citizenAccountId, String citizenCui, String municipalityCode,
            boolean enabledVerified, Long tableSeatId, Instant enrolledAt) {
        this.id = id;
        this.electionId = electionId;
        this.citizenAccountId = citizenAccountId;
        this.citizenCui = citizenCui;
        this.municipalityCode = municipalityCode;
        this.enabledVerified = enabledVerified;
        this.tableSeatId = tableSeatId;
        this.enrolledAt = enrolledAt;
    }
}
