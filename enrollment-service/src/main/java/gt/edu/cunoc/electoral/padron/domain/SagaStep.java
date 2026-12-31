package gt.edu.cunoc.electoral.padron.domain;

import java.time.Instant;

// Paso cumplido de una ejecución y su momento
public record SagaStep(Name name, Instant occurredAt) {

    public enum Name {
        SOLICITUD_ACEPTADA, CIUDADANO_VERIFICADO, RESERVA_INTENTADA, LUGAR_RESERVADO, PADRON_REGISTRADO, LUGAR_LIBERADO
    }
}
