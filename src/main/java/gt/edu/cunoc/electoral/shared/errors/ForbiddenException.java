package gt.edu.cunoc.electoral.shared.errors;

// Base para denegación de acceso.
public class ForbiddenException extends ApplicationException {
    public ForbiddenException(String message) {
        super(message);
    }
}
