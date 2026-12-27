package gt.edu.cunoc.electoral.padron.domain;

// INICIADA termina en COMPLETADA, en FALLIDA si no quedó nada que deshacer, o en COMPENSANDO y después COMPENSADA
public enum SagaStatus {
    INICIADA, COMPLETADA, FALLIDA, COMPENSANDO, COMPENSADA
}
