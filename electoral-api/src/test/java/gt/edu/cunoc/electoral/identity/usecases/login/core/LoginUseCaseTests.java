package gt.edu.cunoc.electoral.identity.usecases.login.core;

import gt.edu.cunoc.electoral.identity.core.exception.InvalidCredentialsException;
import gt.edu.cunoc.electoral.identity.core.port.out.ITokenIssuer;
import gt.edu.cunoc.electoral.identity.domain.Account;
import gt.edu.cunoc.electoral.identity.domain.InMemoryAccounts;
import gt.edu.cunoc.electoral.shared.values.Cui;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Verifica los atributos firmados y que los errores no revelen cuentas
class LoginUseCaseTests {
    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final LoginUseCase login = new LoginUseCase(accounts, accounts, new RecordingIssuer());
    private static final String CUI = "1234567890101";

    @Test
    void signsAccountIdRoleAndCitizenIdentifier() {
        accounts.register(Account.citizen(new Cui(CUI), "prueba@example.org",
                accounts.hash("clave-demo"), Instant.EPOCH));
        LoginResult result = login.execute(new LoginCommand(CUI, "clave-demo"));
        assertEquals(new LoginResult("7:CITIZEN:" + CUI, "Bearer", 3600, "CITIZEN"), result);
    }

    @Test
    void rejectsWrongPassword() {
        accounts.register(Account.citizen(new Cui(CUI), "prueba@example.org",
                accounts.hash("clave-demo"), Instant.EPOCH));
        assertThrows(InvalidCredentialsException.class, () -> login.execute(new LoginCommand(CUI, "incorrecta")));
    }

    @Test
    void rejectsUnknownUsername() {
        assertThrows(InvalidCredentialsException.class, () -> login.execute(new LoginCommand("ausente", "incorrecta")));
    }

    // Permite verificar exactamente qué atributos se enviaron a firmar
    private static final class RecordingIssuer implements ITokenIssuer {
        @Override
        public String issue(String subject, String role, String cui) {
            return subject + ":" + role + ":" + cui;
        }

        @Override
        public long expiresIn() {
            return 3600;
        }
    }
}
