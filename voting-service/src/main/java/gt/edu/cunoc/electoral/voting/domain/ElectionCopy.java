package gt.edu.cunoc.electoral.voting.domain;

import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import java.time.Instant;
import lombok.Getter;

// Copia de la elección con lo que la jornada necesita. La mueven los avisos de electoral-api y su estado solo avanza:
// uno atrasado o repetido no la devuelve a una fase anterior
@Getter
public class ElectionCopy {
    private final Long electionId;
    private final String code;
    private final String name;
    private final Instant closesAt;
    private ElectionStatus status;

    public ElectionCopy(Long electionId, String code, String name, Instant closesAt, ElectionStatus status) {
        this.electionId = electionId;
        this.code = code;
        this.name = name;
        this.closesAt = closesAt;
        this.status = status;
    }

    public static ElectionCopy programmed(Long electionId, String code, String name, Instant closesAt) {
        return new ElectionCopy(electionId, code, name, closesAt, ElectionStatus.PROGRAMADA);
    }

    public void open() {
        if (status == ElectionStatus.PROGRAMADA) {
            status = ElectionStatus.ABIERTA;
        }
    }

    public void close() {
        status = ElectionStatus.CERRADA;
    }

    public boolean isClosed() {
        return status == ElectionStatus.CERRADA;
    }

    // La hora manda aunque el aviso del cierre no haya llegado
    public void requireVotingOpen(Instant now) {
        if (status != ElectionStatus.ABIERTA) {
            throw new ElectionOperationNotAllowedException("No es posible votar con la elección en " + status + ".");
        }
        if (!now.isBefore(closesAt)) {
            throw new ElectionOperationNotAllowedException("El plazo para votar venció el "
                    + GuatemalaTime.readable(closesAt) + " (hora de Guatemala).");
        }
    }

    public void requireVotingStarted() {
        if (status == ElectionStatus.PROGRAMADA) {
            throw new ElectionOperationNotAllowedException(
                    "No es posible consultar la participación con la elección en PROGRAMADA.");
        }
    }

    public void requireClosed() {
        if (!isClosed()) {
            throw new ElectionOperationNotAllowedException(
                    "No es posible publicar resultados con la elección en " + status + ".");
        }
    }
}
