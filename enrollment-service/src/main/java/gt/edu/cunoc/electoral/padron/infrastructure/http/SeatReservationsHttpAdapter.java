package gt.edu.cunoc.electoral.padron.infrastructure.http;

import gt.edu.cunoc.electoral.padron.core.exception.NoSeatsAvailableException;
import gt.edu.cunoc.electoral.padron.core.exception.SeatNotReleasedException;
import gt.edu.cunoc.electoral.padron.core.exception.SeatNotReservedException;
import gt.edu.cunoc.electoral.padron.core.exception.UncertainSeatReservationException;
import gt.edu.cunoc.electoral.padron.core.port.out.ISeatReservations;
import gt.edu.cunoc.electoral.padron.domain.AssignedTable;
import gt.edu.cunoc.electoral.padron.domain.EnrollmentClosedException;
import gt.edu.cunoc.electoral.padron.infrastructure.http.ISeatReservationsClient.ReservedSeat;
import gt.edu.cunoc.electoral.padron.infrastructure.http.ISeatReservationsClient.SeatRequest;
import gt.edu.cunoc.electoral.shared.errors.ApplicationException;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

// Pide y libera lugares en electoral-api y traduce cada respuesta a un resultado del negocio. El reintento va por fuera
// y el circuito por dentro. Van en código y no con anotaciones porque hay que recordar si algún intento pudo llegar:
// después de una duda, ni un rechazo ni un circuito abierto prueban que el lugar quedó libre
@Component
@Slf4j
class SeatReservationsHttpAdapter implements ISeatReservations {
    private static final String SERVICE = "electoral-api";

    private final ISeatReservationsClient client;
    private final CircuitBreaker circuit;
    private final Retry retry;

    SeatReservationsHttpAdapter(ISeatReservationsClient client, CircuitBreakerRegistry circuits,
            RetryRegistry retries) {
        this.client = client;
        this.circuit = circuits.circuitBreaker(SERVICE);
        this.retry = retries.retry(SERVICE);
    }

    @Override
    public AssignedTable reserve(UUID sagaId, Long electionId, String municipalityCode) {
        var request = new SeatRequest(electionId, municipalityCode);
        var mayHaveArrived = new AtomicBoolean();
        try {
            return toTable(retry.executeSupplier(circuit.decorateSupplier(
                    () -> attempt(sagaId, request, mayHaveArrived))));
        } catch (CallNotPermittedException | RestClientException | IllegalStateException failure) {
            throw mayHaveArrived.get() ? new UncertainSeatReservationException() : translate(failure);
        }
    }

    // Sin circuito: compensar no puede esperar a que alguien más compruebe que electoral-api volvió
    @Override
    public void release(UUID sagaId) {
        try {
            retry.executeRunnable(() -> client.release(sagaId));
        } catch (RestClientException | IllegalStateException failure) {
            log.warn("electoral-api no liberó el lugar: {}", causeOf(failure));
            throw new SeatNotReleasedException();
        }
    }

    private ReservedSeat attempt(UUID sagaId, SeatRequest request, AtomicBoolean mayHaveArrived) {
        try {
            return client.reserve(sagaId, request);
        } catch (RestClientException failure) {
            log.warn("electoral-api no reservó: {}", causeOf(failure));
            if (!answeredNo(failure) && !neverSent(failure)) {
                mayHaveArrived.set(true);
            }
            throw failure;
        }
    }

    private static ApplicationException translate(RuntimeException failure) {
        return switch (failure) {
            case HttpClientErrorException.Conflict ignored -> new EnrollmentClosedException();
            case HttpClientErrorException.UnprocessableContent ignored -> new NoSeatsAvailableException();
            default -> new SeatNotReservedException();
        };
    }

    private static boolean answeredNo(RestClientException failure) {
        return failure instanceof HttpClientErrorException;
    }

    private static boolean neverSent(RestClientException failure) {
        return failure instanceof ResourceAccessException && (failure.getCause() instanceof ConnectException
                || failure.getCause() instanceof HttpConnectTimeoutException);
    }

    // El mensaje completo trae la URL; para el log basta el tipo de fallo
    private static String causeOf(RuntimeException failure) {
        return failure.getCause() == null ? failure.getClass().getSimpleName()
                : failure.getCause().getClass().getSimpleName();
    }

    private static AssignedTable toTable(ReservedSeat seat) {
        return new AssignedTable(seat.tableId(), seat.tableCode(), seat.centerCode(), seat.centerName(),
                seat.centerAddress(), seat.departmentCode(), new MunicipalityCode(seat.municipalityCode()));
    }
}
