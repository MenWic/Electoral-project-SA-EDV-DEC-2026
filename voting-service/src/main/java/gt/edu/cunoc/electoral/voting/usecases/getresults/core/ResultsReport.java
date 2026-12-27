package gt.edu.cunoc.electoral.voting.usecases.getresults.core;

import gt.edu.cunoc.electoral.voting.domain.ElectionResults;

public record ResultsReport(String electionCode, String publicationStatus, ElectionResults results) {
}
