package gt.edu.cunoc.electoral.voting.domain;

import lombok.Getter;

// Publicación de los resultados de una elección: primero los preliminares y después los definitivos, una vez cada uno
@Getter
public class ResultsPublication {
    private final Long electionId;
    private PublicationStatus status;

    public ResultsPublication(Long electionId, PublicationStatus status) {
        this.electionId = electionId;
        this.status = status;
    }

    public void publishPreliminary() {
        if (status != PublicationStatus.SIN_PUBLICAR) {
            throw new InvalidPublicationException("Los resultados preliminares ya fueron publicados.");
        }
        status = PublicationStatus.PRELIMINAR;
    }

    public void publishFinal() {
        if (status == PublicationStatus.SIN_PUBLICAR) {
            throw new InvalidPublicationException(
                    "Los resultados definitivos requieren publicar antes los preliminares.");
        }
        if (isFinal()) {
            throw new InvalidPublicationException("Los resultados definitivos ya fueron publicados.");
        }
        status = PublicationStatus.DEFINITIVO;
    }

    public boolean isFinal() {
        return status == PublicationStatus.DEFINITIVO;
    }

    public void requirePublished() {
        if (status == PublicationStatus.SIN_PUBLICAR) {
            throw new ElectionOperationNotAllowedException("Los resultados aún no han sido publicados.");
        }
    }

    public void requireFinal() {
        if (!isFinal()) {
            throw new ElectionOperationNotAllowedException("Los resultados definitivos aún no han sido publicados.");
        }
    }
}
