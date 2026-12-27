package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;

// Fila del padrón con la mesa asignada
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

    @Column(name = "enabled_verified", nullable = false, updatable = false)
    private boolean enabledVerified;

    @Column(name = "table_id", nullable = false, updatable = false)
    private Long tableId;

    @Column(name = "table_code", nullable = false, updatable = false)
    private String tableCode;

    @Column(name = "center_code", nullable = false, updatable = false)
    private String centerCode;

    @Column(name = "center_name", nullable = false, updatable = false)
    private String centerName;

    @Column(name = "center_address", nullable = false, updatable = false)
    private String centerAddress;

    @Column(name = "department_code", nullable = false, updatable = false, columnDefinition = "bpchar(2)")
    private String departmentCode;

    @Column(name = "municipality_code", nullable = false, updatable = false, columnDefinition = "bpchar(4)")
    private String municipalityCode;

    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private Instant enrolledAt;

    protected EnrollmentJpaEntity() { }

    EnrollmentJpaEntity(Long id, Long electionId, Long citizenAccountId, String citizenCui, boolean enabledVerified,
            Long tableId, String tableCode, String centerCode, String centerName, String centerAddress,
            String departmentCode, String municipalityCode, Instant enrolledAt) {
        this.id = id;
        this.electionId = electionId;
        this.citizenAccountId = citizenAccountId;
        this.citizenCui = citizenCui;
        this.enabledVerified = enabledVerified;
        this.tableId = tableId;
        this.tableCode = tableCode;
        this.centerCode = centerCode;
        this.centerName = centerName;
        this.centerAddress = centerAddress;
        this.departmentCode = departmentCode;
        this.municipalityCode = municipalityCode;
        this.enrolledAt = enrolledAt;
    }
}
