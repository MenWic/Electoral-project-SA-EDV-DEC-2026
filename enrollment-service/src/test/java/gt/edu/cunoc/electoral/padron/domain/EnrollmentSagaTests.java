package gt.edu.cunoc.electoral.padron.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EnrollmentSagaTests {
    private static final Instant NOW = Instant.parse("2027-05-01T15:00:00Z");
    private static final Instant LATE = NOW.plusSeconds(12);

    private final EnrollmentSaga saga =
            EnrollmentSaga.start(UUID.randomUUID(), 1L, 10L, NOW, Duration.ofSeconds(12));

    @Test
    void completesAfterEveryStep() {
        givenReservedSeat();

        saga.complete(NOW);

        assertThat(saga.getStatus()).isEqualTo(SagaStatus.COMPLETADA);
        assertThat(saga.getSteps()).extracting(SagaStep::name).containsExactly(SagaStep.Name.SOLICITUD_ACEPTADA,
                SagaStep.Name.CIUDADANO_VERIFICADO, SagaStep.Name.RESERVA_INTENTADA, SagaStep.Name.LUGAR_RESERVADO,
                SagaStep.Name.PADRON_REGISTRADO);
    }

    @Test
    void doesNotCompleteWithoutAReservedSeat() {
        saga.verifyCitizen(NOW);
        saga.requestSeat(NOW);

        assertThatThrownBy(() -> saga.complete(NOW)).isInstanceOf(IllegalStateException.class);
        assertThat(saga.getStatus()).isEqualTo(SagaStatus.INICIADA);
    }

    @Test
    void failsOnlyWhileNoSeatIsTaken() {
        givenReservedSeat();

        assertThatThrownBy(() -> saga.fail("motivo")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void compensatesOnceEvenIfRepeated() {
        givenReservedSeat();
        saga.startCompensation("motivo");

        saga.compensate(NOW);
        saga.compensate(LATE);

        assertThat(saga.getStatus()).isEqualTo(SagaStatus.COMPENSADA);
        assertThat(saga.getFailureReason()).isEqualTo("motivo");
        assertThat(saga.getSteps()).filteredOn(step -> step.name() == SagaStep.Name.LUGAR_LIBERADO).hasSize(1);
    }

    @Test
    void expiresWithoutCompensationIfNoSeatWasRequested() {
        saga.verifyCitizen(NOW);

        saga.expire(LATE);

        assertThat(saga.getStatus()).isEqualTo(SagaStatus.FALLIDA);
    }

    @Test
    void expiresCompensatingAsSoonAsASeatWasRequested() {
        saga.verifyCitizen(NOW);
        saga.requestSeat(NOW);

        saga.expire(LATE);

        assertThat(saga.getStatus()).isEqualTo(SagaStatus.COMPENSANDO);
    }

    @Test
    void doesNotExpireWhileItStillHasTimeOrOnceCompleted() {
        saga.expire(LATE.minusMillis(1));
        assertThat(saga.getStatus()).isEqualTo(SagaStatus.INICIADA);

        givenReservedSeat();
        saga.complete(NOW);
        saga.expire(LATE);
        assertThat(saga.getStatus()).isEqualTo(SagaStatus.COMPLETADA);
    }

    @Test
    void cannotAdvanceOnceRecoveryTookIt() {
        givenReservedSeat();
        saga.expire(LATE);

        assertThatThrownBy(() -> saga.complete(LATE)).isInstanceOf(EnrollmentRequestExpiredException.class);
        assertThatThrownBy(() -> saga.startCompensation("otro"))
                .isInstanceOf(EnrollmentRequestExpiredException.class);
    }

    @Test
    void knowsIfACallStillFits() {
        assertThat(saga.hasTimeFor(Duration.ofSeconds(12), NOW)).isTrue();
        assertThat(saga.hasTimeFor(Duration.ofSeconds(12), NOW.plusMillis(1))).isFalse();
    }

    private void givenReservedSeat() {
        saga.verifyCitizen(NOW);
        saga.requestSeat(NOW);
        saga.reserveSeat(NOW);
    }
}
