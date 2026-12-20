package gt.edu.cunoc.electoral.identity.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

// El ciudadano ya tiene una cuenta.
public class CitizenAlreadyRegisteredException extends ConflictException {
    public CitizenAlreadyRegisteredException() {
        super("El ciudadano ya tiene una cuenta.");
    }
}
