package gt.edu.cunoc.electoral.partidos.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ExternalServiceException;

// El almacenamiento no está disponible.
public class StorageUnavailableException extends ExternalServiceException {
    public StorageUnavailableException() {
        super("El almacenamiento no está disponible.");
    }
}
