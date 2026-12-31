package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

// Fila de un centro de votación
@Entity
@Table(name = "voting_centers", schema = "elections")
@Getter
class VotingCenterJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "election_id", nullable = false, updatable = false)
    private Long electionId;

    @Column(nullable = false, length = 20, updatable = false)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 200)
    private String address;

    @Column(name = "department_code", nullable = false, length = 2, columnDefinition = "bpchar(2)")
    private String departmentCode;

    @Column(name = "municipality_code", nullable = false, length = 4, columnDefinition = "bpchar(4)")
    private String municipalityCode;

    protected VotingCenterJpaEntity() { }

    VotingCenterJpaEntity(Long id, Long electionId, String code, String name, String address,
            String departmentCode, String municipalityCode) {
        this.id = id;
        this.electionId = electionId;
        this.code = code;
        this.name = name;
        this.address = address;
        this.departmentCode = departmentCode;
        this.municipalityCode = municipalityCode;
    }
}
