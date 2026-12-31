package gt.edu.cunoc.electoral.voting.usecases.getresults.core;

import gt.edu.cunoc.electoral.voting.domain.ElectionResults;

// Resultados con su estado de publicación, para distinguir preliminares de definitivos
public record ResultsReport(String electionCode, String publicationStatus, ElectionResults results) {
}
