package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.partidos.core.exception.RequestNotFoundException;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.ReviewProcess;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.shared.errors.ForbiddenException;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.Optional;

// Quién ve una solicitud: revisor y admin todo, el representante lo suyo y el público solo lo aprobado
public final class RequestAccess {
    private RequestAccess() { }

    public static boolean canSeePrivate(Party party, Optional<Actor> viewer) {
        return viewer.filter(actor -> isStaff(actor) || party.isRepresentedBy(actor.accountId())).isPresent();
    }

    // Lo que no puede ver responde 404 para no revelar que existe
    public static void requireVisible(Party party, ReviewProcess review, Optional<Actor> viewer) {
        if (review.status() != ReviewStatus.APROBADO && !canSeePrivate(party, viewer)) {
            throw new RequestNotFoundException();
        }
    }

    public static void requirePrivateAccess(Party party, Optional<Actor> viewer) {
        if (!canSeePrivate(party, viewer)) {
            throw new RequestNotFoundException();
        }
    }

    // El público solo lista aprobadas; el personal puede filtrar por cualquier estado
    public static ReviewStatus listableStatus(Optional<Actor> viewer, ReviewStatus requested) {
        if (viewer.filter(RequestAccess::isStaff).isPresent()) {
            return requested;
        }
        if (requested != null && requested != ReviewStatus.APROBADO) {
            throw new ForbiddenException("Solo se pueden consultar solicitudes aprobadas.");
        }
        return ReviewStatus.APROBADO;
    }

    private static boolean isStaff(Actor actor) {
        return actor.isAdmin() || "REVIEWER".equals(actor.role());
    }
}
