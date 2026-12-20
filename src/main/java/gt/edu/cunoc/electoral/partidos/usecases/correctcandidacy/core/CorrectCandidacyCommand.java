package gt.edu.cunoc.electoral.partidos.usecases.correctcandidacy.core;

import gt.edu.cunoc.electoral.partidos.core.CandidateFields;
import gt.edu.cunoc.electoral.partidos.core.Documents;
import gt.edu.cunoc.electoral.shared.security.Actor;

// Entrada de la operación CorrectCandidacy.
public record CorrectCandidacyCommand(Long id, Actor actor, CandidateFields fields, Documents documents) { }
