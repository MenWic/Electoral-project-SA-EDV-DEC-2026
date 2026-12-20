package gt.edu.cunoc.electoral.partidos.usecases.downloadpartylogo.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

public record DownloadPartyLogoQuery(Long partyId, Optional<Actor> viewer) { }
