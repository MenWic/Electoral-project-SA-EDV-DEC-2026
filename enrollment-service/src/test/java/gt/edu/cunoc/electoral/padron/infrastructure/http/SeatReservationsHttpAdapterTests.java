package gt.edu.cunoc.electoral.padron.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jwt.SignedJWT;
import gt.edu.cunoc.electoral.ElectoralApiStub;
import gt.edu.cunoc.electoral.ElectoralApiStub.Failure;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.padron.core.exception.NoSeatsAvailableException;
import gt.edu.cunoc.electoral.padron.core.exception.SeatNotReleasedException;
import gt.edu.cunoc.electoral.padron.core.exception.SeatNotReservedException;
import gt.edu.cunoc.electoral.padron.core.exception.UncertainSeatReservationException;
import gt.edu.cunoc.electoral.padron.core.port.out.ISeatReservations;
import gt.edu.cunoc.electoral.padron.domain.AssignedTable;
import gt.edu.cunoc.electoral.padron.domain.EnrollmentClosedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreaker.State;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

// Con la configuración real de tiempos, reintentos y circuito: cuenta cuántas veces llega cada petición
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class SeatReservationsHttpAdapterTests {
    private static final UUID SAGA = UUID.fromString("0f8fad5b-d9cb-469f-a165-70867728950e");

    @Autowired
    private ISeatReservations seats;

    @Autowired
    private CircuitBreakerRegistry circuits;

    private CircuitBreaker circuit;

    @BeforeEach
    void electoralApiWorks() {
        ElectoralApiStub.reset(1);
        circuit = circuits.circuitBreaker("electoral-api");
        circuit.reset();
    }

    @Test
    void identifiesItselfAndCarriesTheTrace() throws Exception {
        MDC.put("traceId", "traza-42");
        try {
            assertThat(reserve().tableId()).isEqualTo(4L);
        } finally {
            MDC.remove("traceId");
        }

        var call = ElectoralApiStub.calls("PUT").getFirst();
        var claims = SignedJWT.parse(call.authorization().substring("Bearer ".length())).getJWTClaimsSet();
        assertThat(call.traceId()).isEqualTo("traza-42");
        assertThat(claims.getSubject()).isEqualTo("enrollment-service");
        assertThat(claims.getAudience()).containsExactly("electoral-api");
        assertThat(Duration.between(claims.getIssueTime().toInstant(), claims.getExpirationTime().toInstant()))
                .isEqualTo(Duration.ofMinutes(1));
    }

    @Test
    void translatesRejectionsWithoutRetryingOrCountingThemAsFailures() {
        ElectoralApiStub.failOnReserve(Failure.CLOSED_PHASE);
        assertThatThrownBy(this::reserve).isInstanceOf(EnrollmentClosedException.class);
        ElectoralApiStub.reset(0);
        assertThatThrownBy(this::reserve).isInstanceOf(NoSeatsAvailableException.class);

        assertThat(ElectoralApiStub.calls("PUT")).hasSize(1);
        assertThat(circuit.getMetrics().getNumberOfFailedCalls()).isZero();
    }

    @ParameterizedTest
    @EnumSource(names = {"UNAVAILABLE", "SLOW_AFTER_RESERVING", "CUT_AFTER_RESERVING"})
    void retriesTwiceAndLeavesTheResultInDoubt(Failure failure, CapturedOutput output) {
        ElectoralApiStub.failOnReserve(failure);

        assertThatThrownBy(this::reserve).isInstanceOf(UncertainSeatReservationException.class);

        assertThat(ElectoralApiStub.calls("PUT")).hasSize(3);
        assertThat(circuit.getMetrics().getNumberOfFailedCalls()).isEqualTo(3);
        assertThat(output.getAll()).contains("electoral-api no reservó").doesNotContain("/internal/v1");
    }

    @Test
    void doesNotRepeatAnInternalError() {
        ElectoralApiStub.failOnReserve(Failure.BROKEN);

        assertThatThrownBy(this::reserve).isInstanceOf(UncertainSeatReservationException.class);

        assertThat(ElectoralApiStub.calls("PUT")).hasSize(1);
    }

    // Una solicitud, con todos sus intentos, no le cierra el paso a las demás; dos seguidas, sí. Se cumple con cualquier
    // cantidad de llamadas buenas antes: recién arrancado (0), con pocas y con la ventana llena
    @ParameterizedTest
    @ValueSource(ints = {0, 2, 3, 10})
    void opensWithTheSecondFailedRequest(int served) {
        ElectoralApiStub.reset(served);
        for (int call = 0; call < served; call++) {
            seats.reserve(UUID.randomUUID(), 27L, "0101");
        }
        ElectoralApiStub.failOnReserve(Failure.UNAVAILABLE);

        assertThatThrownBy(this::reserve).isInstanceOf(UncertainSeatReservationException.class);
        assertThat(circuit.getState()).isEqualTo(State.CLOSED);

        assertThatThrownBy(this::reserve).isInstanceOf(UncertainSeatReservationException.class);
        assertThat(circuit.getState()).isEqualTo(State.OPEN);
    }

    @Test
    void stopsCallingWithTheCircuitOpenAndRecovers() {
        circuit.transitionToOpenState();
        assertThatThrownBy(this::reserve).isInstanceOf(SeatNotReservedException.class);
        assertThat(ElectoralApiStub.calls("PUT")).isEmpty();

        circuit.transitionToHalfOpenState();
        reserve();
        reserve();
        assertThat(circuit.getState()).isEqualTo(State.CLOSED);
    }

    @Test
    void releasesEvenWithTheCircuitOpen() {
        reserve();
        circuit.transitionToOpenState();

        seats.release(SAGA);

        assertThat(ElectoralApiStub.occupied()).isZero();
    }

    @Test
    void reportsThatItCouldNotRelease() {
        ElectoralApiStub.failOnRelease(Failure.UNAVAILABLE);

        assertThatThrownBy(() -> seats.release(SAGA)).isInstanceOf(SeatNotReleasedException.class);

        assertThat(ElectoralApiStub.calls("DELETE")).hasSize(3);
    }

    private AssignedTable reserve() {
        return seats.reserve(SAGA, 27L, "0101");
    }
}
