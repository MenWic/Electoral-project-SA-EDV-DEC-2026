package gt.edu.cunoc.electoral.civilregistry.core.moduleapi;

import java.util.Optional;

// Única puerta hacia los ciudadanos de RENAP. Vacío = el CUI no existe; si RENAP falla lanza
// RegistryUnavailableException. Nunca se llama dentro de una transacción.
public interface ICitizenRegistry {
    Optional<CitizenRecord> findByCui(String cui);
}
