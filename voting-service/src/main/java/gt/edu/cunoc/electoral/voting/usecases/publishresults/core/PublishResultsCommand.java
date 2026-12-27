package gt.edu.cunoc.electoral.voting.usecases.publishresults.core;

public record PublishResultsCommand(String electionCode, ResultsRelease release) {
}
