package gt.edu.cunoc.electoral.voting.core.event;

// EleccionCerrada: termina la recepción de papeletas y desencadena el escrutinio
public record ElectionClosed(Long electionId) {
}
