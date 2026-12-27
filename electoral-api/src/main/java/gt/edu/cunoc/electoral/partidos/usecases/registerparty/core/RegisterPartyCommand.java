package gt.edu.cunoc.electoral.partidos.usecases.registerparty.core;

import gt.edu.cunoc.electoral.shared.security.Actor;

public record RegisterPartyCommand(String electionCode, Actor representative, String name, String acronym,
        String phone, byte[] logo, byte[] legalDocument) { }
