package gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacyphoto.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// Entrada de la operación DownloadCandidacyPhoto.
public record DownloadCandidacyPhotoQuery(Long id, Optional<Actor> actor) { }
