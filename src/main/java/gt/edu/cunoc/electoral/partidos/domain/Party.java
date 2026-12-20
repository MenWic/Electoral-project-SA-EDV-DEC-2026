package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.partidos.core.exception.IneligibleException;
import java.time.Instant;

// Partido con representante inmutable y revisión propia.
public record Party(Long id, Long electionId, String name, String acronym, String phone, Long
        representativeAccountId, String representativeCui, Long logoFileId, Long legalDocumentFileId,
        ReviewProcess review) {
    public static Party register(Long electionId, String name, String acronym, String phone,
            Long by, String cui, Long logo, Long legal, Instant at) {
        var process = new ReviewProcess(null);
        process.submit(by, at);
        return new Party(null, electionId, name.strip(), acronym.strip(), phone, by, cui, logo, legal, process);
    }

    public Party correct(String name, String acronym, String phone, Long logo, Long legal, Instant at) {
        review.resubmit(representativeAccountId, at);
        return new Party(id, electionId, name.strip(), acronym.strip(), phone, representativeAccountId,
                representativeCui, logo, legal, review);
    }

    public void requireApproval() {
        if (review.status() != ReviewStatus.APROBADO) {
            throw new IneligibleException("Se requiere un partido aprobado.");
        }
    }
}
