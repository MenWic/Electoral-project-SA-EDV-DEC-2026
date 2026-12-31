package gt.edu.cunoc.electoral.padron.infrastructure.http;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PutExchange;

// Reservas de lugar que publica electoral-api
@HttpExchange("/internal/v1/seat-reservations")
interface ISeatReservationsClient {

    @PutExchange("/{sagaId}")
    ReservedSeat reserve(@PathVariable UUID sagaId, @RequestBody SeatRequest request);

    @DeleteExchange("/{sagaId}")
    void release(@PathVariable UUID sagaId);

    record SeatRequest(Long electionId, String municipalityCode) {
    }

    record ReservedSeat(Long tableId, String tableCode, String centerCode, String centerName, String centerAddress,
            String departmentCode, String municipalityCode) {
    }
}
