package gt.edu.cunoc.electoral.padron.usecases.getenrollmentrequest.core;

import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.UUID;

public record GetEnrollmentRequestQuery(String electionCode, UUID requestId, Actor actor) {
}
