package gt.edu.cunoc.electoral.shared.errors;

// Un sistema del que depende la operación no respondió: 503, y quien llama puede reintentar
public class ExternalServiceException extends ApplicationException {
    public ExternalServiceException(String message) {
        super(message);
    }
}
