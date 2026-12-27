package gt.edu.cunoc.electoral.notifications.core.event;

// CuentaRegistrada: contacto de una cuenta nueva
public record AccountRegistered(Long accountId, String email) {
    @Override
    public String toString() {
        return "AccountRegistered[protegido]";
    }
}
