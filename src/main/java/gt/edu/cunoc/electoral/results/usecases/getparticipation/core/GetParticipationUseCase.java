package gt.edu.cunoc.electoral.results.usecases.getparticipation.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.padron.core.moduleapi.IEnrollmentStats;
import gt.edu.cunoc.electoral.padron.core.moduleapi.MunicipalityEnrollment;
import gt.edu.cunoc.electoral.results.domain.ParticipationReport;
import gt.edu.cunoc.electoral.voting.core.moduleapi.IBallotTally;
import gt.edu.cunoc.electoral.voting.core.moduleapi.MunicipalityBallots;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "participación pública": empadronados, papeletas aceptadas, participación y abstención por
// nivel, desde la apertura. No muestra preferencias de voto
@Service
public class GetParticipationUseCase {
    private final IElectionLookup elections;
    private final IElectionGuard guard;
    private final IEnrollmentStats enrollment;
    private final IBallotTally tally;

    public GetParticipationUseCase(IElectionLookup elections, IElectionGuard guard, IEnrollmentStats enrollment,
            IBallotTally tally) {
        this.elections = elections;
        this.guard = guard;
        this.enrollment = enrollment;
        this.tally = tally;
    }

    @Transactional(readOnly = true)
    public ParticipationResult execute(GetParticipationQuery query) {
        ElectionSummary election = elections.getByCode(query.electionCode());
        guard.check(election.id(), ElectionOperation.VIEW_PARTICIPATION);
        Map<String, Long> enrolled = enrollment.enrolledByMunicipality(election.id()).stream()
                .collect(Collectors.toMap(MunicipalityEnrollment::municipalityCode, MunicipalityEnrollment::enrolled));
        Map<String, Long> ballots = tally.ballotsByMunicipality(election.id()).stream()
                .collect(Collectors.toMap(MunicipalityBallots::municipalityCode, MunicipalityBallots::ballots));
        return new ParticipationResult(election.code(), election.status(),
                ParticipationReport.from(enrolled, ballots));
    }
}
