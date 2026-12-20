package gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// viewer vacío = consulta anónima
public record GetCandidacyQuery(Long candidacyId, Optional<Actor> viewer) { }
