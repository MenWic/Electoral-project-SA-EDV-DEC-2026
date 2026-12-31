package gt.edu.cunoc.electoral.padron.infrastructure.messaging;

import gt.edu.cunoc.electoral.padron.core.event.ElectionProgrammed;
import gt.edu.cunoc.electoral.padron.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.padron.domain.ElectionCopy;
import gt.edu.cunoc.electoral.shared.messaging.EventEnvelope;
import gt.edu.cunoc.electoral.shared.messaging.EventTopology;
import gt.edu.cunoc.electoral.shared.messaging.IncomingEvents;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

// Todo lo que padron escucha de otros servicios: al programarse una elección queda habilitado su empadronamiento
@Component
class PadronListener {
    private final IncomingEvents incoming;
    private final IElectionCopyRepository elections;
    private final ObjectMapper json;

    PadronListener(IncomingEvents incoming, IElectionCopyRepository elections, ObjectMapper json) {
        this.incoming = incoming;
        this.elections = elections;
        this.json = json;
    }

    @RabbitListener(queues = EventTopology.ENROLLMENT_QUEUE)
    void on(@Payload EventEnvelope event, @Header(name = "X-Trace-Id", required = false) String traceId) {
        incoming.handle(event, traceId, () -> dispatch(event));
    }

    private void dispatch(EventEnvelope event) {
        switch (event.type()) {
            case "EleccionProgramada" -> copy(json.treeToValue(event.data(), ElectionProgrammed.class));
            default -> throw new IllegalArgumentException("Evento sin consumidor: " + event.type());
        }
    }

    private void copy(ElectionProgrammed election) {
        elections.saveIfAbsent(new ElectionCopy(election.electionId(), election.code(),
                election.enrollmentDeadline(), election.startsAt()));
    }
}
