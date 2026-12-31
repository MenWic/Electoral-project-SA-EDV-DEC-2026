package gt.edu.cunoc.electoral.notifications.core.event;

// RevisionResuelta: decisión sobre un partido o una candidatura. Un partido no tiene cargo y aprobar no lleva motivo
public record ReviewResolved(RequestType requestType, Long requestId, Long representativeAccountId,
        String subjectName, String position, String newStatus, String reason) {

    public enum RequestType { PARTY, CANDIDACY }
}
