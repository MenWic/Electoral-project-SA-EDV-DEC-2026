package gt.edu.cunoc.electoral.shared.errors;

// El recurso no existe o quien pregunta no puede saber que existe: 404
public class NotFoundException extends ApplicationException {
    public NotFoundException(String message) {
        super(message);
    }
}
