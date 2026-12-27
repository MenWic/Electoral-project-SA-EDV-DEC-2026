package gt.edu.cunoc.electoral.voting.domain;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import java.util.List;
import java.util.UUID;

// Papeleta emitida: solo sabe la elección, el municipio y las selecciones, nunca quién votó ni cuándo
// Se valida al emitirse contra la papeleta del votante y después no cambia
public final class CastBallot {
    private final UUID id;
    private final Long electionId;
    private final MunicipalityCode municipalityCode;
    private final List<Selection> selections;

    private CastBallot(UUID id, Long electionId, MunicipalityCode municipalityCode, List<Selection> selections) {
        this.id = id;
        this.electionId = electionId;
        this.municipalityCode = municipalityCode;
        this.selections = List.copyOf(selections);
    }

    // El id llega desde afuera para que el dominio no decida cómo se genera (UUID v4 aleatorio)
    public static CastBallot cast(UUID id, Long electionId, MunicipalityCode municipalityCode,
            List<BallotOption> ballot, List<Selection> selections) {
        for (Position position : Position.values()) {
            long count = selections.stream().filter(selection -> selection.position() == position).count();
            if (count != 1) {
                throw new InvalidBallotException("La papeleta debe tener exactamente una opción para " + position
                        + ": una candidatura de su papeleta o el voto en blanco.");
            }
        }
        for (Selection selection : selections) {
            if (!selection.isBlank() && !isOffered(ballot, selection)) {
                throw new InvalidBallotException("La opción " + selection.optionId() + " no pertenece a su papeleta "
                        + "para " + selection.position() + ".");
            }
        }
        return new CastBallot(id, electionId, municipalityCode, selections);
    }

    private static boolean isOffered(List<BallotOption> ballot, Selection selection) {
        return ballot.stream().anyMatch(option -> option.position() == selection.position()
                && option.id().equals(selection.optionId()));
    }

    public UUID getId() { return id; }
    public Long getElectionId() { return electionId; }
    public MunicipalityCode getMunicipalityCode() { return municipalityCode; }
    public List<Selection> getSelections() { return selections; }
}
