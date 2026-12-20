package gt.edu.cunoc.electoral.elections.usecases.installvotingtable.core;

public record InstallVotingTableCommand(String electionCode, String centerCode, String code, int capacity) {
}
