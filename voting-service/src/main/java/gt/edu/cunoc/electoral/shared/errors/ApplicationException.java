package gt.edu.cunoc.electoral.shared.errors;

public abstract class ApplicationException extends RuntimeException {
    protected ApplicationException(String message) {
        super(message);
    }
}
