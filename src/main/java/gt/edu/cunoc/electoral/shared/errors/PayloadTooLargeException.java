package gt.edu.cunoc.electoral.shared.errors;

// Base para cargas demasiado grandes.
public class PayloadTooLargeException extends ApplicationException {
    public PayloadTooLargeException(String message) {
        super(message);
    }
}
