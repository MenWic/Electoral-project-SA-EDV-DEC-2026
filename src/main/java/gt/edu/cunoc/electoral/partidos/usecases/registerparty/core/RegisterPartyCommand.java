package gt.edu.cunoc.electoral.partidos.usecases.registerparty.core;

import gt.edu.cunoc.electoral.partidos.core.Documents;
import gt.edu.cunoc.electoral.partidos.core.PartyFields;
import gt.edu.cunoc.electoral.shared.security.Actor;

// Entrada de la operación RegisterParty.
public record RegisterPartyCommand(String code, Actor actor, PartyFields fields, Documents documents) { }
