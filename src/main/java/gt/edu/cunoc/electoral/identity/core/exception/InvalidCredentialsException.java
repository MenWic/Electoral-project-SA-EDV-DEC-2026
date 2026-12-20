package gt.edu.cunoc.electoral.identity.core.exception;

import gt.edu.cunoc.electoral.shared.errors.UnauthenticatedException;

// Identificador o contraseña incorrectos.
public class InvalidCredentialsException extends UnauthenticatedException {
    public InvalidCredentialsException() {
        super("Identificador o contraseña incorrectos.");
    }
}
