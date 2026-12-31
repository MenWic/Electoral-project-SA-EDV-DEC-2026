package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

// Fila de una mesa con su cupo
@Entity
@Table(name = "voting_tables", schema = "elections")
@Getter
class VotingTableJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "center_id", nullable = false, updatable = false)
    private Long centerId;

    @Column(nullable = false, length = 20, updatable = false)
    private String code;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private int occupied;

    protected VotingTableJpaEntity() { }

    VotingTableJpaEntity(Long id, Long centerId, String code, int capacity, int occupied) {
        this.id = id;
        this.centerId = centerId;
        this.code = code;
        this.capacity = capacity;
        this.occupied = occupied;
    }
}
