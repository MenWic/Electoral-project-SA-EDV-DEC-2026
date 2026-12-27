package gt.edu.cunoc.electoral.elections.usecases.transitionelection.core;

public record TransitionElectionCommand(String code, ElectionTransition transition) {
}
