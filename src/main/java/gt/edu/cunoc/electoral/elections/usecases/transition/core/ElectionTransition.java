package gt.edu.cunoc.electoral.elections.usecases.transition.core;

// Transiciones que ejecuta el administrador. Programar se agrega con el padrón (requiere candidaturas).
public enum ElectionTransition {
    OPEN, CLOSE, PUBLISH_PRELIMINARY_RESULTS, PUBLISH_FINAL_RESULTS
}
