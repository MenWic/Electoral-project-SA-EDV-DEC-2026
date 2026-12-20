package gt.edu.cunoc.electoral.elections.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

// Un municipio con alcaldías activas conserva al menos un centro.
public class LastCenterRequiredException extends ConflictException {
    public LastCenterRequiredException() {
        super("El municipio tiene candidaturas de alcaldía activas y requiere al menos un centro.");
    }
}
