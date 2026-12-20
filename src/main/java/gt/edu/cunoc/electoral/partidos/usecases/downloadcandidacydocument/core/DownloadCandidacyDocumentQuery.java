package gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacydocument.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// Entrada de la operación DownloadCandidacyDocument.
public record DownloadCandidacyDocumentQuery(Long id, Optional<Actor> actor) { }
