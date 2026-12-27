package gt.edu.cunoc.electoral.shared.errors;

// Un dato no cumple el formato esperado y la validación del Endpoint no lo detecta: 400
public class InvalidInputException extends ApplicationException {
    public InvalidInputException(String message) {
        super(message);
    }
}
