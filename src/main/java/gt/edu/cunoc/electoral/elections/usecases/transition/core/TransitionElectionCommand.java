package gt.edu.cunoc.electoral.elections.usecases.transition.core;

public record TransitionElectionCommand(String code, ElectionTransition transition) {
}
