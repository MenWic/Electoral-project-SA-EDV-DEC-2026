package gt.edu.cunoc.electoral.partidos.usecases.downloadpartydocument.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// Entrada de la operación DownloadPartyDocument.
public record DownloadPartyDocumentQuery(Long id, Optional<Actor> actor) { }
