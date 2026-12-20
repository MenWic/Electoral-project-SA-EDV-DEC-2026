package gt.edu.cunoc.electoral.shared.persistence;

import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;

// Permite traducir la violación de una restricción con nombre a la excepción del negocio que le corresponde.
public final class ConstraintNames {
    private ConstraintNames() { }

    public static boolean matches(DataIntegrityViolationException violation, String constraintName) {
        String target = constraintName.toLowerCase(Locale.ROOT);
        for (Throwable cause = violation; cause != null; cause = cause.getCause()) {
            String message = cause.getMessage();
            if (message != null && message.toLowerCase(Locale.ROOT).contains(target)) {
                return true;
            }
        }
        return false;
    }
}
