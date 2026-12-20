package gt.edu.cunoc.electoral.partidos.usecases.listcandidacies.core;

import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// Entrada de la operación ListCandidacies.
public record ListCandidaciesQuery(String code, Optional<Actor> actor, ReviewStatus status, Position position,
        String municipalityCode, int page, int size) { }
