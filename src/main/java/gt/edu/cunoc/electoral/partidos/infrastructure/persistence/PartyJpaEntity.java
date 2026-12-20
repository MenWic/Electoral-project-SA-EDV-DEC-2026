package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

// Fila de parties sin lógica de negocio.
@Entity
@Table(name = "parties", schema = "partidos")
@Getter
class PartyJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "election_id", nullable = false)
    private Long electionId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "acronym", nullable = false, length = 10)
    private String acronym;

    @Column(name = "phone", nullable = false, length = 8)
    private String phone;

    @Column(name = "representative_account_id", nullable = false)
    private Long representativeAccountId;

    @Column(name = "representative_cui", nullable = false, length = 13)
    private String representativeCui;

    @Column(name = "logo_file_id", nullable = false)
    private Long logoFileId;

    @Column(name = "legal_document_file_id", nullable = false)
    private Long legalDocumentFileId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ReviewStatus status;

    protected PartyJpaEntity() { }

    PartyJpaEntity(Long id, Long electionId, String name, String acronym, String phone, Long
                representativeAccountId, String representativeCui, Long logoFileId, Long legalDocumentFileId,
                ReviewStatus status) {
        this.id = id;
        this.electionId = electionId;
        this.name = name;
        this.acronym = acronym;
        this.phone = phone;
        this.representativeAccountId = representativeAccountId;
        this.representativeCui = representativeCui;
        this.logoFileId = logoFileId;
        this.legalDocumentFileId = legalDocumentFileId;
        this.status = status;
    }
}
