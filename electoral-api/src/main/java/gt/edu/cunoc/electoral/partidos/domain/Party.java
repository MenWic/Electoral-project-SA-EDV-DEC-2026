package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.shared.errors.ForbiddenException;
import gt.edu.cunoc.electoral.shared.values.Cui;
import java.time.Instant;

// Partido político de una elección: su representante no cambia y su solicitud pasa por revisión
public record Party(Long id, Long electionId, String name, String acronym, String phone,
        Long representativeAccountId, Cui representativeCui, Long logoFileId, Long legalDocumentFileId,
        ReviewProcess review) {

    public static Party register(Long electionId, String name, String acronym, String phone,
            Long representativeAccountId, Cui representativeCui, Long logoFileId, Long legalDocumentFileId,
            Instant at) {
        var review = new ReviewProcess(null);
        review.submit(representativeAccountId, at);
        return new Party(null, electionId, name.strip(), acronym.strip(), phone, representativeAccountId,
                representativeCui, logoFileId, legalDocumentFileId, review);
    }

    public Party correct(String name, String acronym, String phone, Long logoFileId, Long legalDocumentFileId,
            Instant at) {
        review.resubmit(representativeAccountId, at);
        return new Party(id, electionId, name.strip(), acronym.strip(), phone, representativeAccountId,
                representativeCui, logoFileId, legalDocumentFileId, review);
    }

    public boolean isRepresentedBy(Long accountId) {
        return representativeAccountId.equals(accountId);
    }

    public void requireRepresentative(Long accountId) {
        if (!isRepresentedBy(accountId)) {
            throw new ForbiddenException("Solo el representante del partido puede hacer esta operación.");
        }
    }

    public void requireApproval() {
        if (review.status() != ReviewStatus.APROBADO) {
            throw new IneligibleException("Se requiere un partido aprobado.");
        }
    }
}
