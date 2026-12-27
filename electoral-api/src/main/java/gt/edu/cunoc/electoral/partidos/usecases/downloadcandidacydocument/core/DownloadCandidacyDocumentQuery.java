package gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacydocument.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

public record DownloadCandidacyDocumentQuery(Long candidacyId, Optional<Actor> viewer) { }
