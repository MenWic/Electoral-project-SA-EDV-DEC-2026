package gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacyphoto.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

public record DownloadCandidacyPhotoQuery(Long candidacyId, Optional<Actor> viewer) { }
