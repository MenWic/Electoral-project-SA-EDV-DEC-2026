package gt.edu.cunoc.electoral.partidos.usecases.listparties.core;

import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// status en null = todos los que el viewer puede ver
public record ListPartiesQuery(String electionCode, Optional<Actor> viewer, ReviewStatus status, int page,
        int size) { }
