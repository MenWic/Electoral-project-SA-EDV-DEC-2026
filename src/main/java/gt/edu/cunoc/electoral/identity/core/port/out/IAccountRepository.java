package gt.edu.cunoc.electoral.identity.core.port.out;

import gt.edu.cunoc.electoral.identity.domain.Account;
import java.util.Optional;

// Operaciones sobre cuentas necesarias para registro, inicio de sesión y arranque.
public interface IAccountRepository {
    Optional<Account> findByCui(String cui);

    Optional<Account> findByUsername(String username);

    Account register(Account citizen);

    void addStaffIfAbsent(Account staff);
}
