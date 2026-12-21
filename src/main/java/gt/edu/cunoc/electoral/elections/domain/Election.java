package gt.edu.cunoc.electoral.elections.domain;

import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import java.time.Instant;
import java.util.List;

// Raíz del agregado: la elección avanza por fases y solo el administrador la mueve
// Cada transición valida su condición y el calendario; si no aplica, lanza excepción
public class Election {
    private final Long id;
    private final String code;
    private String name;
    private ElectionCalendar calendar;
    private ElectionStatus status;
    private Instant preliminaryPublishedAt;

    public Election(Long id, String code, String name, ElectionCalendar calendar, ElectionStatus status,
            Instant preliminaryPublishedAt) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.calendar = calendar;
        this.status = status;
        this.preliminaryPublishedAt = preliminaryPublishedAt;
    }

    public static Election configure(String code, String name, ElectionCalendar calendar) {
        return new Election(null, Codes.normalize(code), name.strip(), calendar, ElectionStatus.CONFIGURACION, null);
    }

    public void requireEditable() {
        if (status != ElectionStatus.CONFIGURACION) {
            throw new ElectionNotEditableException(status);
        }
    }

    public void reschedule(String newName, ElectionCalendar newCalendar) {
        requireEditable();
        this.name = newName.strip();
        this.calendar = newCalendar;
    }

    public void schedule(Instant now, ScheduleReadiness readiness) {
        requireStatus(ElectionStatus.CONFIGURACION, "programar");
        if (now.isBefore(calendar.candidacyDeadline())) {
            throw new InvalidElectionTransitionException("La elección no puede programarse antes del límite de "
                    + "candidaturas (" + GuatemalaTime.readable(calendar.candidacyDeadline()) + ").");
        }
        List<String> missing = readiness.missing();
        if (!missing.isEmpty()) {
            throw new InvalidElectionTransitionException("La elección no puede programarse: "
                    + String.join("; ", missing) + ".");
        }
        status = ElectionStatus.PROGRAMADA;
    }

    public void open(Instant now) {
        requireStatus(ElectionStatus.PROGRAMADA, "abrir");
        if (now.isBefore(calendar.startsAt())) {
            throw new InvalidElectionTransitionException("La elección no puede abrirse antes del inicio de la "
                    + "jornada (" + GuatemalaTime.readable(calendar.startsAt()) + ").");
        }
        status = ElectionStatus.ABIERTA;
    }

    public void close(Instant now) {
        requireStatus(ElectionStatus.ABIERTA, "cerrar");
        if (now.isBefore(calendar.closesAt())) {
            throw new InvalidElectionTransitionException("La elección no puede cerrarse antes del cierre de la "
                    + "jornada (" + GuatemalaTime.readable(calendar.closesAt()) + ").");
        }
        status = ElectionStatus.CERRADA;
    }

    public void publishPreliminaryResults(Instant now) {
        requireStatus(ElectionStatus.CERRADA, "publicar los resultados preliminares");
        if (preliminaryPublishedAt != null) {
            throw new InvalidElectionTransitionException("Los resultados preliminares ya fueron publicados.");
        }
        preliminaryPublishedAt = now;
    }

    public void publishFinalResults() {
        requireStatus(ElectionStatus.CERRADA, "publicar los resultados definitivos");
        if (preliminaryPublishedAt == null) {
            throw new InvalidElectionTransitionException(
                    "Los resultados definitivos requieren publicar antes los preliminares.");
        }
        status = ElectionStatus.PUBLICADA;
    }

    public PublicationState publicationState() {
        if (status == ElectionStatus.PUBLICADA) {
            return PublicationState.DEFINITIVO;
        }
        if (status != ElectionStatus.CERRADA) {
            return null;
        }
        return preliminaryPublishedAt == null ? PublicationState.SIN_PUBLICAR : PublicationState.PRELIMINAR;
    }

    public boolean isIn(ElectionStatus expected) {
        return status == expected;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public ElectionCalendar getCalendar() { return calendar; }
    public ElectionStatus getStatus() { return status; }
    public Instant getPreliminaryPublishedAt() { return preliminaryPublishedAt; }

    private void requireStatus(ElectionStatus expected, String action) {
        if (status != expected) {
            throw new InvalidElectionTransitionException("Para " + action + " la elección debe estar en "
                    + expected + "; su estado es " + status + ".");
        }
    }
}
