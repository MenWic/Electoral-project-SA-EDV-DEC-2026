package gt.edu.cunoc.electoral.partidos.usecases.downloadpartylogo.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// Entrada de la operación DownloadPartyLogo.
public record DownloadPartyLogoQuery(Long id, Optional<Actor> actor) { }
