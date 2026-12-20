package gt.edu.cunoc.electoral.partidos.usecases.registercandidacy.core;

import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.shared.security.Actor;

public record RegisterCandidacyCommand(String electionCode, Actor representative, String candidateCui,
        Position position, String municipalityCode, byte[] photo, byte[] legalDocument) { }
