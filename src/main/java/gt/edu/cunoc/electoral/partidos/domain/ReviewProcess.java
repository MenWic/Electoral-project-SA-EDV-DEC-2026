package gt.edu.cunoc.electoral.partidos.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Estados de revisión de un partido o una candidatura y los movimientos pendientes de guardar en el historial
public final class ReviewProcess {
    private final List<ReviewRecord> pending = new ArrayList<>();
    private ReviewStatus status;

    public ReviewProcess(ReviewStatus status) {
        this.status = status;
    }

    public ReviewStatus status() {
        return status;
    }

    public List<ReviewRecord> pendingRecords() {
        return List.copyOf(pending);
    }

    public boolean isActive() {
        return status != null && status != ReviewStatus.RECHAZADO;
    }

    public boolean isEditable() {
        return status == ReviewStatus.OBSERVADO;
    }

    public void requireEditable() {
        if (!isEditable()) {
            throw new InvalidReviewException();
        }
    }

    public void submit(Long by, Instant at) {
        change(null, ReviewStatus.PENDIENTE, null, by, at);
    }

    public void resubmit(Long by, Instant at) {
        change(ReviewStatus.OBSERVADO, ReviewStatus.PENDIENTE, null, by, at);
    }

    public void approve(Long by, Instant at) {
        change(ReviewStatus.PENDIENTE, ReviewStatus.APROBADO, null, by, at);
    }

    public void observe(String reason, Long by, Instant at) {
        change(ReviewStatus.PENDIENTE, ReviewStatus.OBSERVADO, reason, by, at);
    }

    public void reject(String reason, Long by, Instant at) {
        change(ReviewStatus.PENDIENTE, ReviewStatus.RECHAZADO, reason, by, at);
    }

    public void decide(Decision decision, String reason, Long by, Instant at) {
        switch (decision) {
            case APPROVE -> approve(by, at);
            case OBSERVE -> observe(reason, by, at);
            case REJECT -> reject(reason, by, at);
        }
    }

    private void change(ReviewStatus expected, ReviewStatus next, String reason, Long by, Instant at) {
        if (status != expected) {
            throw new InvalidReviewException();
        }
        if ((next == ReviewStatus.OBSERVADO || next == ReviewStatus.RECHAZADO)
                && (reason == null || reason.isBlank())) {
            throw new ReasonRequiredException();
        }
        pending.add(new ReviewRecord(status, next, reason == null ? null : reason.strip(), by, at));
        status = next;
    }
}
