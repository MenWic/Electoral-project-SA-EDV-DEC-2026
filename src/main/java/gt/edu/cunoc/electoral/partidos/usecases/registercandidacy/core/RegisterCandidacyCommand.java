package gt.edu.cunoc.electoral.partidos.usecases.registercandidacy.core;

import gt.edu.cunoc.electoral.partidos.core.CandidateFields;
import gt.edu.cunoc.electoral.partidos.core.Documents;
import gt.edu.cunoc.electoral.shared.security.Actor;

// Entrada de la operación RegisterCandidacy.
public record RegisterCandidacyCommand(String code, Actor actor, CandidateFields fields, Documents documents) { }
