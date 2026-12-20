package gt.edu.cunoc.electoral.elections.usecases.installtable.core;

public record InstallVotingTableCommand(String electionCode, String centerCode, String code, int capacity) {
}
