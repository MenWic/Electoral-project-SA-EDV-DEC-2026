package gt.edu.cunoc.electoral.elections.usecases.resizevotingtable.core;

public record ResizeVotingTableCommand(String electionCode, String centerCode, String tableCode, int capacity) {
}
