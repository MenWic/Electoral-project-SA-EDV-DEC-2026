package gt.edu.cunoc.electoral.shared.errors;

// La petición es correcta pero una regla de negocio no la permite: 422
public class BusinessRuleException extends ApplicationException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
