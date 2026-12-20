package gt.edu.cunoc.electoral.civilregistry.core.moduleapi;

import gt.edu.cunoc.electoral.shared.errors.ExternalServiceException;

// RENAP no respondió a tiempo o falló: el trámite se detiene sin registrar nada (503).
public class RegistryUnavailableException extends ExternalServiceException {
    public RegistryUnavailableException() {
        super("El registro de ciudadanos no está disponible. Intente de nuevo en unos minutos.");
    }
}
