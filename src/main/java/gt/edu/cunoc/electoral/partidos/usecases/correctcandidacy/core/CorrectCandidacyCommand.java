package gt.edu.cunoc.electoral.partidos.usecases.correctcandidacy.core;

import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.shared.security.Actor;

// Un archivo en null conserva el que ya tenía la solicitud
public record CorrectCandidacyCommand(Long candidacyId, Actor representative, String candidateCui,
        Position position, String municipalityCode, byte[] photo, byte[] legalDocument) { }
