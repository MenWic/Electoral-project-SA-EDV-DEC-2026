package gt.edu.cunoc.electoral.partidos.core.exception;

import gt.edu.cunoc.electoral.shared.errors.NotFoundException;

// No se encontró la solicitud o el recurso.
public class RequestNotFoundException extends NotFoundException {
    public RequestNotFoundException() {
        super("No se encontró la solicitud o el recurso.");
    }
}
