package gt.edu.cunoc.electoral.elections.usecases.removetable.core;

public record RemoveVotingTableCommand(String electionCode, String centerCode, String tableCode) {
}
