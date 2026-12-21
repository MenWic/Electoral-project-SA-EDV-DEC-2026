package gt.edu.cunoc.electoral.voting.usecases.getmyballot.core;

public record GetMyBallotQuery(String electionCode, Long citizenAccountId) {
}
