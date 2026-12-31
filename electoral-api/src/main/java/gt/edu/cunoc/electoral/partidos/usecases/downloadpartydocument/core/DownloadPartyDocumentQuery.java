package gt.edu.cunoc.electoral.partidos.usecases.downloadpartydocument.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

public record DownloadPartyDocumentQuery(Long partyId, Optional<Actor> viewer) { }
