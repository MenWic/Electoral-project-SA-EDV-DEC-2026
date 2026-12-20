package gt.edu.cunoc.electoral.results.usecases.getresults.core;

import gt.edu.cunoc.electoral.results.domain.ElectionResults;

public record ResultsReport(String electionCode, String publicationStatus, ElectionResults results) {
}
