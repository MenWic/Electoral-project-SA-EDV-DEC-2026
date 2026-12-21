package gt.edu.cunoc.electoral.partidos.usecases.getparty.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// viewer vacío = consulta anónima
public record GetPartyQuery(Long partyId, Optional<Actor> viewer) { }
