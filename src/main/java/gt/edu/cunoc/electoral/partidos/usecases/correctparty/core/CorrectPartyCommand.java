package gt.edu.cunoc.electoral.partidos.usecases.correctparty.core;

import gt.edu.cunoc.electoral.partidos.core.Documents;
import gt.edu.cunoc.electoral.partidos.core.PartyFields;
import gt.edu.cunoc.electoral.shared.security.Actor;

// Entrada de la operación CorrectParty.
public record CorrectPartyCommand(Long id, Actor actor, PartyFields fields, Documents documents) { }
