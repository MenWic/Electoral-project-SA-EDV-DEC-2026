package gt.edu.cunoc.electoral.voting.usecases.getparticipation.core;

import gt.edu.cunoc.electoral.voting.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.voting.core.port.out.ICastBallotRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IResultsPublicationRepository;
import gt.edu.cunoc.electoral.voting.core.readmodel.MunicipalityBallots;
import gt.edu.cunoc.electoral.voting.core.readmodel.MunicipalityEnrollment;
import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import gt.edu.cunoc.electoral.voting.domain.ParticipationReport;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "participación pública": empadronados, papeletas aceptadas, participación y abstención por
// nivel, desde la apertura. No muestra preferencias de voto
@Service
public class GetParticipationUseCase {
    private static final String PUBLISHED = "PUBLICADA";

    private final IElectionCopyRepository elections;
    private final IResultsPublicationRepository publications;
    private final IEnrolledVoterRepository voters;
    private final ICastBallotRepository castBallots;

    public GetParticipationUseCase(IElectionCopyRepository elections, IResultsPublicationRepository publications,
            IEnrolledVoterRepository voters, ICastBallotRepository castBallots) {
        this.elections = elections;
        this.publications = publications;
        this.voters = voters;
        this.castBallots = castBallots;
    }

    @Transactional(readOnly = true)
    public ParticipationResult execute(GetParticipationQuery query) {
        ElectionCopy election = elections.findByCode(query.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        election.requireVotingStarted();
        Long electionId = election.getElectionId();
        Map<String, Long> enrolled = voters.enrolledByMunicipality(electionId).stream()
                .collect(Collectors.toMap(MunicipalityEnrollment::municipalityCode, MunicipalityEnrollment::enrolled));
        Map<String, Long> ballots = castBallots.ballotsByMunicipality(electionId).stream()
                .collect(Collectors.toMap(MunicipalityBallots::municipalityCode, MunicipalityBallots::ballots));
        // Publicar los definitivos es lo que lleva la elección a PUBLICADA
        String status = publications.findByElection(electionId).isFinal() ? PUBLISHED : election.getStatus().name();
        return new ParticipationResult(election.getCode(), status, ParticipationReport.from(enrolled, ballots));
    }
}
