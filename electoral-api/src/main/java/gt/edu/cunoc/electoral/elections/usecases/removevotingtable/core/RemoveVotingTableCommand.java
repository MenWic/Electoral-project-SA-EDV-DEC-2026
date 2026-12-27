package gt.edu.cunoc.electoral.elections.usecases.removevotingtable.core;

public record RemoveVotingTableCommand(String electionCode, String centerCode, String tableCode) {
}
