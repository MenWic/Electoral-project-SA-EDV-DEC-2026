package gt.edu.cunoc.electoral.shared.errors;

// Base para fallos de autenticación.
public class UnauthenticatedException extends ApplicationException {
    public UnauthenticatedException(String message) {
        super(message);
    }
}
