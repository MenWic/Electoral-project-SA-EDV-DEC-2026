package gt.edu.cunoc.electoral.elections.domain;

import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import java.time.Instant;
import java.util.List;

// Raíz del agregado: la elección avanza por fases. El administrador la mueve hasta CERRADA y la publicación de los
// resultados definitivos la termina
// Cada transición valida su condición y el calendario; si no aplica, lanza excepción
public class Election {
    private final Long id;
    private final String code;
    private String name;
    private ElectionCalendar calendar;
    private ElectionStatus status;

    public Election(Long id, String code, String name, ElectionCalendar calendar, ElectionStatus status) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.calendar = calendar;
        this.status = status;
    }

    public static Election configure(String code, String name, ElectionCalendar calendar) {
        return new Election(null, Codes.normalize(code), name.strip(), calendar, ElectionStatus.CONFIGURACION);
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
        // Se abre al programar y vence en su límite: programada tarde, nadie alcanzaría a empadronarse
        if (!now.isBefore(calendar.enrollmentDeadline())) {
            throw new EnrollmentPeriodEndedException(calendar.enrollmentDeadline());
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

    // Sigue a la publicación de los resultados definitivos en voting-service; un aviso repetido no cambia nada
    public void publish() {
        if (status == ElectionStatus.PUBLICADA) {
            return;
        }
        requireStatus(ElectionStatus.CERRADA, "publicar");
        status = ElectionStatus.PUBLICADA;
    }

    public boolean isIn(ElectionStatus expected) {
        return status == expected;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public ElectionCalendar getCalendar() { return calendar; }
    public ElectionStatus getStatus() { return status; }

    private void requireStatus(ElectionStatus expected, String action) {
        if (status != expected) {
            throw new InvalidElectionTransitionException("Para " + action + " la elección debe estar en "
                    + expected + "; su estado es " + status + ".");
        }
    }
}
