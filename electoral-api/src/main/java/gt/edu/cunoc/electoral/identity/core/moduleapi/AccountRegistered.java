package gt.edu.cunoc.electoral.identity.core.moduleapi;

import gt.edu.cunoc.electoral.shared.messaging.OutgoingEvent;

// Cuenta ciudadana nueva con su correo de contacto. Es el único evento que lleva el correo, y nunca el CUI
public record AccountRegistered(Long accountId, String email) implements OutgoingEvent {
    @Override
    public String type() {
        return "CuentaRegistrada";
    }

    @Override
    public String toString() {
        return "AccountRegistered[protegido]";
    }
}
