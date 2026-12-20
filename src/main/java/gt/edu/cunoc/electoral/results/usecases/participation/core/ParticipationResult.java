package gt.edu.cunoc.electoral.results.usecases.participation.core;

import gt.edu.cunoc.electoral.results.domain.ParticipationReport;

public record ParticipationResult(String electionCode, String electionStatus, ParticipationReport report) {
}
