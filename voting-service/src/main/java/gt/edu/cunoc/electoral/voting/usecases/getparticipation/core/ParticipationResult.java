package gt.edu.cunoc.electoral.voting.usecases.getparticipation.core;

import gt.edu.cunoc.electoral.voting.domain.ParticipationReport;

public record ParticipationResult(String electionCode, String electionStatus, ParticipationReport report) {
}
