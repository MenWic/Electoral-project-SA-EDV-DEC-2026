package gt.edu.cunoc.electoral.shared.errors;

// El estado actual ya no admite la operación, por ejemplo un duplicado: 409
public class ConflictException extends ApplicationException {
    public ConflictException(String message) {
        super(message);
    }
}
