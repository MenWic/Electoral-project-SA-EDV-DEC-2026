package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.partidos.domain.Position;

// Datos modificables de la postulación.
public record CandidateFields(String candidateCui, Position position, String municipalityCode) { }
