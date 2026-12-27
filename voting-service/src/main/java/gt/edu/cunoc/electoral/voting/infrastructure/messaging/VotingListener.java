package gt.edu.cunoc.electoral.voting.infrastructure.messaging;

import gt.edu.cunoc.electoral.shared.messaging.EventEnvelope;
import gt.edu.cunoc.electoral.shared.messaging.EventTopology;
import gt.edu.cunoc.electoral.shared.messaging.IncomingEvents;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import gt.edu.cunoc.electoral.voting.core.VotingDay;
import gt.edu.cunoc.electoral.voting.core.event.CitizenEnrolled;
import gt.edu.cunoc.electoral.voting.core.event.ElectionClosed;
import gt.edu.cunoc.electoral.voting.core.event.ElectionOpened;
import gt.edu.cunoc.electoral.voting.core.event.ElectionProgrammed;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

// Todo lo que voting escucha de otros servicios. Con estas copias, votar no depende de que alguno esté disponible
@Component
class VotingListener {
    private final IncomingEvents incoming;
    private final VotingDay votingDay;
    private final IEnrolledVoterRepository voters;
    private final ObjectMapper json;

    VotingListener(IncomingEvents incoming, VotingDay votingDay, IEnrolledVoterRepository voters, ObjectMapper json) {
        this.incoming = incoming;
        this.votingDay = votingDay;
        this.voters = voters;
        this.json = json;
    }

    @RabbitListener(queues = EventTopology.VOTING_QUEUE)
    void on(@Payload EventEnvelope event, @Header(name = "X-Trace-Id", required = false) String traceId) {
        incoming.handle(event, traceId, () -> dispatch(event));
    }

    private void dispatch(EventEnvelope event) {
        switch (event.type()) {
            case "EleccionProgramada" -> prepare(json.treeToValue(event.data(), ElectionProgrammed.class));
            case "EleccionAbierta" ->
                    votingDay.open(json.treeToValue(event.data(), ElectionOpened.class).electionId());
            case "EleccionCerrada" ->
                    votingDay.close(json.treeToValue(event.data(), ElectionClosed.class).electionId());
            case "EmpadronamientoConfirmado" -> copy(json.treeToValue(event.data(), CitizenEnrolled.class));
            default -> throw new IllegalArgumentException("Evento sin consumidor: " + event.type());
        }
    }

    private void prepare(ElectionProgrammed election) {
        votingDay.prepare(ElectionCopy.programmed(election.electionId(), election.code(), election.name(),
                election.closesAt()), election.options().stream()
                        .map(option -> toBallotOption(election.electionId(), option))
                        .toList());
    }

    private void copy(CitizenEnrolled enrolled) {
        voters.saveIfAbsent(new EnrolledVoter(enrolled.electionId(), enrolled.citizenAccountId(),
                enrolled.tableId(), new MunicipalityCode(enrolled.municipalityCode())));
    }

    private static BallotOption toBallotOption(Long electionId, ElectionProgrammed.Candidacy candidacy) {
        return BallotOption.copyOf(electionId, candidacy.candidacyId(), candidacy.position(),
                MunicipalityCode.ofNullable(candidacy.municipalityCode()), candidacy.candidateNames(),
                candidacy.partyName(), candidacy.partyAcronym());
    }
}
