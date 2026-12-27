package gt.edu.cunoc.electoral.identity.domain;

import gt.edu.cunoc.electoral.identity.core.port.out.IAccountRepository;
import gt.edu.cunoc.electoral.identity.core.port.out.IPasswordHasher;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Doble de cuentas y contraseñas para comprobar efectos sin infraestructura
public final class InMemoryAccounts implements IAccountRepository, IPasswordHasher {
    private final List<Account> accounts = new ArrayList<>();

    @Override
    public Optional<Account> findByCui(String cui) {
        return accounts.stream().filter(a -> a.cui() != null && cui.equals(a.cui().value())).findFirst();
    }

    @Override
    public Optional<Account> findByUsername(String username) {
        return accounts.stream().filter(a -> username.equals(a.username())).findFirst();
    }

    @Override
    public Account register(Account citizen) {
        var saved = new Account(7L, citizen.role(), null, citizen.cui(), citizen.email(),
                citizen.passwordHash(), citizen.createdAt());
        accounts.add(saved);
        return saved;
    }

    @Override
    public void addStaffIfAbsent(Account staff) {
        accounts.add(staff);
    }

    public int count() {
        return accounts.size();
    }

    @Override
    public String hash(String password) {
        return "prueba-" + password;
    }

    @Override
    public boolean matches(String password, String hash) {
        return hash(password).equals(hash);
    }
}
