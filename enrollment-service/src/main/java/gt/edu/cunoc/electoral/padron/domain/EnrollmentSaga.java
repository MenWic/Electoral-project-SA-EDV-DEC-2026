package gt.edu.cunoc.electoral.padron.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;

// Ejecución de la SAGA del empadronamiento: protege qué puede pasar después de cada paso
// Con un lugar pedido nunca termina en FALLIDA por tiempo: se compensa, porque la reserva pudo quedar hecha
@Getter
public class EnrollmentSaga {
    private final UUID id;
    private final Long electionId;
    private final Long citizenAccountId;
    private SagaStatus status;
    private String failureReason;
    private final Instant startedAt;
    private final Instant expiresAt;
    private final List<SagaStep> steps;

    public EnrollmentSaga(UUID id, Long electionId, Long citizenAccountId, SagaStatus status, String failureReason,
            Instant startedAt, Instant expiresAt, List<SagaStep> steps) {
        this.id = id;
        this.electionId = electionId;
        this.citizenAccountId = citizenAccountId;
        this.status = status;
        this.failureReason = failureReason;
        this.startedAt = startedAt;
        this.expiresAt = expiresAt;
        this.steps = new ArrayList<>(steps);
    }

    public static EnrollmentSaga start(UUID id, Long electionId, Long citizenAccountId, Instant now,
            Duration timeLimit) {
        return new EnrollmentSaga(id, electionId, citizenAccountId, SagaStatus.INICIADA, null, now,
                now.plus(timeLimit), List.of(new SagaStep(SagaStep.Name.SOLICITUD_ACEPTADA, now)));
    }

    public void verifyCitizen(Instant now) {
        requireStarted();
        reach(SagaStep.Name.CIUDADANO_VERIFICADO, now);
    }

    // Se guarda antes de llamar: si el proceso cae durante la reserva, queda claro que hay que liberarla
    public void requestSeat(Instant now) {
        requireStarted();
        reach(SagaStep.Name.RESERVA_INTENTADA, now);
    }

    public void reserveSeat(Instant now) {
        requireStarted();
        reach(SagaStep.Name.LUGAR_RESERVADO, now);
    }

    public void complete(Instant now) {
        requireStarted();
        if (!reached(SagaStep.Name.LUGAR_RESERVADO)) {
            throw new IllegalStateException("Sin un lugar reservado la SAGA no se completa");
        }
        reach(SagaStep.Name.PADRON_REGISTRADO, now);
        status = SagaStatus.COMPLETADA;
    }

    // Solo si es seguro que no quedó un lugar ocupado
    public void fail(String reason) {
        requireStarted();
        if (reached(SagaStep.Name.LUGAR_RESERVADO)) {
            throw new IllegalStateException("Con un lugar reservado la SAGA se compensa");
        }
        status = SagaStatus.FALLIDA;
        failureReason = reason;
    }

    public void startCompensation(String reason) {
        requireStarted();
        status = SagaStatus.COMPENSANDO;
        failureReason = reason;
    }

    // Quien atiende la solicitud y la recuperación pueden liberar a la vez: el segundo no cambia nada
    public void compensate(Instant now) {
        if (status == SagaStatus.COMPENSADA) {
            return;
        }
        if (status != SagaStatus.COMPENSANDO) {
            throw new IllegalStateException("No hay una compensación en curso");
        }
        reach(SagaStep.Name.LUGAR_LIBERADO, now);
        status = SagaStatus.COMPENSADA;
    }

    // La usa la recuperación. Si la ejecución terminó por su cuenta entretanto, no la toca
    public void expire(Instant now) {
        if (status != SagaStatus.INICIADA || now.isBefore(expiresAt)) {
            return;
        }
        String reason = "La solicitud no terminó a tiempo.";
        if (reached(SagaStep.Name.RESERVA_INTENTADA)) {
            startCompensation(reason);
        } else {
            fail(reason);
        }
    }

    public boolean hasTimeFor(Duration call, Instant now) {
        return !now.plus(call).isAfter(expiresAt);
    }

    public boolean isCompensating() {
        return status == SagaStatus.COMPENSANDO;
    }

    private void requireStarted() {
        if (status != SagaStatus.INICIADA) {
            throw new EnrollmentRequestExpiredException(id);
        }
    }

    private void reach(SagaStep.Name step, Instant now) {
        steps.add(new SagaStep(step, now));
    }

    private boolean reached(SagaStep.Name step) {
        return steps.stream().anyMatch(done -> done.name() == step);
    }
}
