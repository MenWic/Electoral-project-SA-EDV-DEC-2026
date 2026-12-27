package gt.edu.cunoc.electoral.voting.infrastructure.messaging;

import gt.edu.cunoc.electoral.shared.messaging.EventEnvelope;
import gt.edu.cunoc.electoral.shared.messaging.EventTopology;
import gt.edu.cunoc.electoral.shared.messaging.IncomingEvents;
import gt.edu.cunoc.electoral.voting.core.event.CitizenEnrolled;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

// Copia a cada empadronado antes de la jornada: así votar no depende de enrollment-service
@Component
class EnrolledVotersListener {
    private final IncomingEvents incoming;
    private final IEnrolledVoterRepository voters;
    private final ObjectMapper json;

    EnrolledVotersListener(IncomingEvents incoming, IEnrolledVoterRepository voters, ObjectMapper json) {
        this.incoming = incoming;
        this.voters = voters;
        this.json = json;
    }

    @RabbitListener(queues = EventTopology.VOTING_QUEUE)
    void on(@Payload EventEnvelope event, @Header(name = "X-Trace-Id", required = false) String traceId) {
        incoming.handle(event, traceId, () -> dispatch(event));
    }

    private void dispatch(EventEnvelope event) {
        switch (event.type()) {
            case "EmpadronamientoConfirmado" -> copy(json.treeToValue(event.data(), CitizenEnrolled.class));
            default -> throw new IllegalArgumentException("Evento sin consumidor: " + event.type());
        }
    }

    private void copy(CitizenEnrolled enrolled) {
        voters.saveIfAbsent(new EnrolledVoter(enrolled.electionId(), enrolled.citizenAccountId(),
                enrolled.tableId(), enrolled.municipalityCode()));
    }
}
