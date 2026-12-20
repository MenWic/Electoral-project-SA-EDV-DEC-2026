package gt.edu.cunoc.electoral.identity.bootstrap;

import gt.edu.cunoc.electoral.configuration.BootstrapProperties;
import gt.edu.cunoc.electoral.identity.core.port.out.IAccountRepository;
import gt.edu.cunoc.electoral.identity.core.port.out.IPasswordHasher;
import gt.edu.cunoc.electoral.identity.domain.Account;
import gt.edu.cunoc.electoral.identity.domain.Role;
import java.time.Clock;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

// Crea el personal que falta sin modificar credenciales ni roles existentes.
@Component
class StaffInitializer implements ApplicationRunner {
    private final BootstrapProperties properties;
    private final IAccountRepository accounts;
    private final IPasswordHasher passwords;
    private final Clock clock;

    StaffInitializer(BootstrapProperties properties, IAccountRepository accounts,
            IPasswordHasher passwords, Clock clock) {
        this.properties = properties;
        this.accounts = accounts;
        this.passwords = passwords;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        ensureAccount(Role.ADMIN, properties.adminUsername(), properties.adminPassword());
        for (String entry : properties.reviewers()) {
            String[] pair = entry.split(":", 2);
            ensureAccount(Role.REVIEWER, pair[0], pair[1]);
        }
    }

    private void ensureAccount(Role role, String username, String password) {
        if (accounts.findByUsername(username).isEmpty()) {
            accounts.addStaffIfAbsent(Account.staff(role, username, passwords.hash(password), clock.instant()));
        }
    }
}
