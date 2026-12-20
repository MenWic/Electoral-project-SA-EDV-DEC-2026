package gt.edu.cunoc.electoral.partidos.usecases.listcandidacies.core;

import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// Los filtros en null no filtran
public record ListCandidaciesQuery(String electionCode, Optional<Actor> viewer, ReviewStatus status,
        Position position, String municipalityCode, int page, int size) { }
