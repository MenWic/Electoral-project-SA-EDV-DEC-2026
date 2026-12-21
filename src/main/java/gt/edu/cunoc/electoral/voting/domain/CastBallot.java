package gt.edu.cunoc.electoral.voting.domain;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

// Papeleta emitida: solo sabe la elección, el municipio y las selecciones, nunca quién votó ni cuándo
// Se valida al emitirse contra la papeleta del votante y después no cambia
public final class CastBallot {
    private final UUID id;
    private final Long electionId;
    private final String municipalityCode;
    private final List<Selection> selections;

    private CastBallot(UUID id, Long electionId, String municipalityCode, List<Selection> selections) {
        this.id = id;
        this.electionId = electionId;
        this.municipalityCode = municipalityCode;
        this.selections = List.copyOf(selections);
    }

    // El id llega desde afuera para que el dominio no decida cómo se genera (UUID v4 aleatorio)
    public static CastBallot cast(UUID id, Long electionId, String municipalityCode, List<BallotOption> ballot,
            List<Selection> selections) {
        for (Position position : Position.values()) {
            long count = selections.stream().filter(selection -> selection.position() == position).count();
            if (count != 1) {
                throw new InvalidBallotException("La papeleta debe tener exactamente una opción para " + position
                        + ": una candidatura de su papeleta o el voto en blanco.");
            }
        }
        Set<String> offered = ballot.stream()
                .map(option -> option.position() + ":" + option.id())
                .collect(Collectors.toSet());
        for (Selection selection : selections) {
            if (!selection.isBlank() && !offered.contains(selection.position() + ":" + selection.optionId())) {
                throw new InvalidBallotException("La opción " + selection.optionId() + " no pertenece a su papeleta "
                        + "para " + selection.position() + ".");
            }
        }
        return new CastBallot(id, electionId, municipalityCode, selections);
    }

    public UUID getId() { return id; }
    public Long getElectionId() { return electionId; }
    public String getMunicipalityCode() { return municipalityCode; }
    public List<Selection> getSelections() { return selections; }
}
