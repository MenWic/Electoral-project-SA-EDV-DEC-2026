package gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// Entrada de la operación GetCandidacy.
public record GetCandidacyQuery(Long id, Optional<Actor> actor) { }
