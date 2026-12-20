package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.partidos.core.exception.InvalidReviewException;
import gt.edu.cunoc.electoral.partidos.core.exception.ReasonRequiredException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Pruebas de las reglas del dominio.
class ReviewProcessTests {
    private final Instant at = Instant.EPOCH;
    private final ReviewProcess process = new ReviewProcess(null);

    @Test
    void recordsFourStepsInOrder() {
        process.submit(7L, at);
        process.observe(" Falta firma ", 9L, at.plusSeconds(1));
        assertTrue(process.isEditable());
        process.resubmit(7L, at.plusSeconds(2));
        process.approve(9L, at.plusSeconds(3));
        assertEquals(List.of(
                new ReviewRecord(null, ReviewStatus.PENDIENTE, null, 7L, at),
                new ReviewRecord(ReviewStatus.PENDIENTE, ReviewStatus.OBSERVADO, "Falta firma", 9L, at.plusSeconds(1)),
                new ReviewRecord(ReviewStatus.OBSERVADO, ReviewStatus.PENDIENTE, null, 7L, at.plusSeconds(2)),
                new ReviewRecord(ReviewStatus.PENDIENTE, ReviewStatus.APROBADO, null, 9L, at.plusSeconds(3))),
                process.pendingRecords());
        assertTrue(process.isActive());
        assertThrows(InvalidReviewException.class, () -> process.reject("Cambio", 9L, at));
        assertThrows(InvalidReviewException.class, () -> process.resubmit(7L, at));
    }

    @Test
    void requiresReasonsAndKeepsRejectionFinal() {
        process.submit(7L, at);
        assertThrows(ReasonRequiredException.class, () -> process.observe(" ", 9L, at));
        assertThrows(ReasonRequiredException.class, () -> process.reject(null, 9L, at));
        assertThrows(InvalidReviewException.class, () -> process.resubmit(7L, at));
        process.reject("Fuera de norma", 9L, at);
        assertFalse(process.isActive());
        assertFalse(process.isEditable());
        assertThrows(InvalidReviewException.class, () -> process.approve(9L, at));
        assertThrows(InvalidReviewException.class, () -> process.submit(7L, at));
        assertEquals(2, process.pendingRecords().size());
    }
}
