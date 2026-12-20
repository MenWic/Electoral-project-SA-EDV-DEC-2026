package gt.edu.cunoc.electoral.partidos.usecases.listparties.core;

import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// Entrada de la operación ListParties.
public record ListPartiesQuery(String code, Optional<Actor> actor, ReviewStatus status, int page, int size) { }
