package gt.edu.cunoc.electoral.elections.infrastructure.messaging;

import gt.edu.cunoc.electoral.elections.core.event.FinalResultsPublished;
import gt.edu.cunoc.electoral.elections.usecases.publishelection.core.PublishElectionCommand;
import gt.edu.cunoc.electoral.elections.usecases.publishelection.core.PublishElectionUseCase;
import gt.edu.cunoc.electoral.shared.messaging.EventEnvelope;
import gt.edu.cunoc.electoral.shared.messaging.EventTopology;
import gt.edu.cunoc.electoral.shared.messaging.IncomingEvents;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

// Todo lo que elections escucha de otros servicios
@Component
class ElectionsListener {
    private final IncomingEvents incoming;
    private final PublishElectionUseCase publishElection;
    private final ObjectMapper json;

    ElectionsListener(IncomingEvents incoming, PublishElectionUseCase publishElection, ObjectMapper json) {
        this.incoming = incoming;
        this.publishElection = publishElection;
        this.json = json;
    }

    @RabbitListener(queues = EventTopology.ELECTORAL_QUEUE)
    void on(@Payload EventEnvelope event, @Header(name = "X-Trace-Id", required = false) String traceId) {
        incoming.handle(event, traceId, () -> publishElection.execute(new PublishElectionCommand(
                json.treeToValue(event.data(), FinalResultsPublished.class).electionId())));
    }
}
