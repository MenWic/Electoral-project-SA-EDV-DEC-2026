package gt.edu.cunoc.electoral.partidos.usecases.getparty.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// Entrada de la operación GetParty.
public record GetPartyQuery(Long id, Optional<Actor> actor) { }
