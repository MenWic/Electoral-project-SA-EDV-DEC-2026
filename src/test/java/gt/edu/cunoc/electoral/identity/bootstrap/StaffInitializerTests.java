package gt.edu.cunoc.electoral.identity.bootstrap;

import gt.edu.cunoc.electoral.configuration.BootstrapProperties;
import gt.edu.cunoc.electoral.identity.domain.InMemoryAccounts;
import gt.edu.cunoc.electoral.identity.domain.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

// El arranque repetido no cambia credenciales existentes.
class StaffInitializerTests {
    @Test
    void preservesStaffOnRestart() {
        var accounts = new InMemoryAccounts();
        var properties = new BootstrapProperties("admin", "clave-demo", List.of("rev:clave-demo"));
        var clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        new StaffInitializer(properties, accounts, accounts, clock).run(null);
        var changed = new BootstrapProperties("admin", "distinta", List.of("rev:distinta"));
        new StaffInitializer(changed, accounts, accounts, clock).run(null);

        assertEquals(2, accounts.count());
        assertEquals(Role.REVIEWER, accounts.findByUsername("rev").orElseThrow().role());
        assertEquals(accounts.hash("clave-demo"), accounts.findByUsername("admin").orElseThrow().passwordHash());
    }

    @Test
    void rejectsMalformedReviewers() {
        assertFalse(new BootstrapProperties("admin", "clave-demo", List.of("rev")).isStaffValid());
        assertFalse(new BootstrapProperties("admin", "clave-demo", List.of("admin:clave")).isStaffValid());
    }
}
