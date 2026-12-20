package gt.edu.cunoc.electoral.elections.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperationNotAllowedException;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ElectionCalendar;
import gt.edu.cunoc.electoral.elections.domain.ElectionStatus;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Function;

// Tabla fase × operación del enunciado en un solo lugar. Un plazo vale si now < límite; venció si now >= límite.
final class ElectionOperationPolicy {
    private ElectionOperationPolicy() { }

    public static void ensureAllowed(Election election, ElectionOperation operation, Instant now) {
        Rule rule = ruleFor(operation);
        if (!rule.phases().contains(election.getStatus())) {
            throw new ElectionOperationNotAllowedException("No es posible " + operation.description()
                    + " con la elección en " + election.getStatus() + ".");
        }
        if (rule.deadline() != null) {
            Instant deadline = rule.deadline().apply(election.getCalendar());
            if (!now.isBefore(deadline)) {
                throw new ElectionOperationNotAllowedException("El plazo para " + operation.description()
                        + " venció el " + GuatemalaTime.readable(deadline) + " (hora de Guatemala).");
            }
        }
        if (operation == ElectionOperation.VIEW_RESULTS && election.getPreliminaryPublishedAt() == null) {
            throw new ElectionOperationNotAllowedException("Los resultados aún no han sido publicados.");
        }
    }

    private static Rule ruleFor(ElectionOperation operation) {
        return switch (operation) {
            case REGISTER_PARTY -> new Rule(EnumSet.of(ElectionStatus.CONFIGURACION), ElectionCalendar::partyDeadline);
            case REGISTER_CANDIDACY ->
                    new Rule(EnumSet.of(ElectionStatus.CONFIGURACION), ElectionCalendar::candidacyDeadline);
            case REVIEW_REQUEST, MANAGE_STRUCTURE -> new Rule(EnumSet.of(ElectionStatus.CONFIGURACION), null);
            case ENROLL -> new Rule(EnumSet.of(ElectionStatus.PROGRAMADA), ElectionCalendar::enrollmentDeadline);
            case CAST_VOTE -> new Rule(EnumSet.of(ElectionStatus.ABIERTA), ElectionCalendar::closesAt);
            case VIEW_PARTICIPATION -> new Rule(
                    EnumSet.of(ElectionStatus.ABIERTA, ElectionStatus.CERRADA, ElectionStatus.PUBLICADA), null);
            case VIEW_RESULTS -> new Rule(EnumSet.of(ElectionStatus.CERRADA, ElectionStatus.PUBLICADA), null);
            case EXPORT_FINAL_RESULTS -> new Rule(EnumSet.of(ElectionStatus.PUBLICADA), null);
        };
    }

    private record Rule(Set<ElectionStatus> phases, Function<ElectionCalendar, Instant> deadline) { }
}
