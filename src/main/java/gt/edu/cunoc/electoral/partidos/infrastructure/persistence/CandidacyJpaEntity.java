package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;

// Fila de candidacies sin lógica de negocio.
@Entity
@Table(name = "candidacies", schema = "partidos")
@Getter
class CandidacyJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "party_id", nullable = false)
    private Long partyId;

    @Column(name = "election_id", nullable = false)
    private Long electionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "position", nullable = false, length = 20)
    private Position position;

    @Column(name = "municipality_code", length = 4, columnDefinition = "bpchar(4)")
    private String municipalityCode;

    @Column(name = "candidate_cui", nullable = false, length = 13)
    private String candidateCui;

    @Column(name = "candidate_names", nullable = false, columnDefinition = "text")
    private String candidateNames;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Column(name = "photo_file_id", nullable = false)
    private Long photoFileId;

    @Column(name = "legal_document_file_id", nullable = false)
    private Long legalDocumentFileId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ReviewStatus status;

    protected CandidacyJpaEntity() { }

    CandidacyJpaEntity(Long id, Long partyId, Long electionId, Position position, String municipalityCode, String
                candidateCui, String candidateNames, LocalDate birthDate, Long photoFileId, Long
                legalDocumentFileId, ReviewStatus status) {
        this.id = id;
        this.partyId = partyId;
        this.electionId = electionId;
        this.position = position;
        this.municipalityCode = municipalityCode;
        this.candidateCui = candidateCui;
        this.candidateNames = candidateNames;
        this.birthDate = birthDate;
        this.photoFileId = photoFileId;
        this.legalDocumentFileId = legalDocumentFileId;
        this.status = status;
    }
}
