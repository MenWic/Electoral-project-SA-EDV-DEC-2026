package gt.edu.cunoc.electoral.identity.usecases.registercitizen.core;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.RegistryUnavailableException;
import gt.edu.cunoc.electoral.identity.core.exception.CitizenAlreadyRegisteredException;
import gt.edu.cunoc.electoral.identity.core.exception.CitizenNotEnabledException;
import gt.edu.cunoc.electoral.identity.core.exception.CitizenNotInRegistryException;
import gt.edu.cunoc.electoral.identity.core.moduleapi.AccountRegistered;
import gt.edu.cunoc.electoral.identity.domain.InMemoryAccounts;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

// Comprueba la elegibilidad y que ningún fallo deje una cuenta parcial
class RegisterCitizenUseCaseTests {
    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final List<Object> published = new ArrayList<>();
    private final RegisterCitizenCommand command = new RegisterCitizenCommand(
            "1234567890101", "prueba@example.org", "clave-ficticia");

    @Test
    void savesOnlyTheHash() {
        RegisterCitizenResult result = register(cui -> citizen(true));
        assertEquals(7L, result.id());
        assertEquals(accounts.hash(command.password()), accounts.findByCui(command.cui()).orElseThrow().passwordHash());
    }

    @Test
    void announcesTheContactOfTheNewAccount() {
        register(cui -> citizen(true));
        assertEquals(List.of(new AccountRegistered(7L, command.email())), published);
    }

    @Test
    void rejectsDuplicateBeforeRegistryCall() {
        register(cui -> citizen(true));
        assertThrows(CitizenAlreadyRegisteredException.class, () -> register(cui -> fail("Consulta innecesaria")));
        assertEquals(1, accounts.count());
    }

    @Test
    void rejectsUnknownCitizen() {
        assertThrows(CitizenNotInRegistryException.class, () -> register(cui -> Optional.empty()));
        assertEquals(0, accounts.count());
        assertEquals(List.of(), published);
    }

    @Test
    void rejectsDisabledCitizen() {
        assertThrows(CitizenNotEnabledException.class, () -> register(cui -> citizen(false)));
        assertEquals(0, accounts.count());
    }

    @Test
    void stopsOnUnavailableRegistry() {
        assertThrows(RegistryUnavailableException.class, () -> register(cui -> {
            throw new RegistryUnavailableException();
        }));
        assertEquals(0, accounts.count());
    }

    private Optional<CitizenRecord> citizen(boolean enabled) {
        return Optional.of(new CitizenRecord(command.cui(), "Ana", "Prueba", LocalDate.of(1990, 1, 1),
                "01", "0101", enabled));
    }

    private RegisterCitizenResult register(ICitizenRegistry registry) {
        return new RegisterCitizenUseCase(accounts, registry, accounts, published::add, new RunningTransaction(),
                Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)).execute(command);
    }

    // Ejecuta el callback sin base de datos
    private static final class RunningTransaction extends TransactionTemplate {
        @Override
        public <T> T execute(TransactionCallback<T> action) {
            return action.doInTransaction(new SimpleTransactionStatus());
        }
    }
}
