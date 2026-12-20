package gt.edu.cunoc.electoral.partidos.usecases.correctparty.core;

import gt.edu.cunoc.electoral.shared.security.Actor;

// Un archivo en null conserva el que ya tenía la solicitud
public record CorrectPartyCommand(Long partyId, Actor representative, String name, String acronym, String phone,
        byte[] logo, byte[] legalDocument) { }
