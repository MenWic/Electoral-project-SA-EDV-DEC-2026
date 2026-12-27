package gt.edu.cunoc.electoral.shared.errors;

// Raíz de los errores previstos: GlobalExceptionHandler traduce cada subtipo a su código HTTP y muestra su mensaje
public abstract class ApplicationException extends RuntimeException {
    protected ApplicationException(String message) {
        super(message);
    }
}
