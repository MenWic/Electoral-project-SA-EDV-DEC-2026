package gt.edu.cunoc.electoral.identity.core.moduleapi;

import java.util.Optional;

// Consulta de contacto para notifications, sin exponer datos de autenticación.
public interface IAccountLookup {
    Optional<AccountContact> contactOf(Long accountId);
}
