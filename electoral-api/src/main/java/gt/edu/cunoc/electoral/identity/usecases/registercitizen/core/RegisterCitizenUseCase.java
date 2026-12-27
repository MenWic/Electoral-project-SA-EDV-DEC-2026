package gt.edu.cunoc.electoral.identity.usecases.registercitizen.core;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.identity.core.exception.CitizenAlreadyRegisteredException;
import gt.edu.cunoc.electoral.identity.core.exception.CitizenNotEnabledException;
import gt.edu.cunoc.electoral.identity.core.exception.CitizenNotInRegistryException;
import gt.edu.cunoc.electoral.identity.core.moduleapi.AccountRegistered;
import gt.edu.cunoc.electoral.identity.core.port.out.IAccountRepository;
import gt.edu.cunoc.electoral.identity.core.port.out.IPasswordHasher;
import gt.edu.cunoc.electoral.identity.domain.Account;
import gt.edu.cunoc.electoral.shared.values.Cui;
import java.time.Clock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// Caso de uso "registrar ciudadano". RENAP se consulta antes de abrir la transacción
// Dentro: la cuenta y su evento se confirman juntos o ninguno
@Service
@Slf4j
public class RegisterCitizenUseCase {
    private final IAccountRepository accounts;
    private final ICitizenRegistry registry;
    private final IPasswordHasher passwords;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transactions;
    private final Clock clock;

    public RegisterCitizenUseCase(IAccountRepository accounts, ICitizenRegistry registry,
            IPasswordHasher passwords, ApplicationEventPublisher events, TransactionTemplate transactions,
            Clock clock) {
        this.accounts = accounts;
        this.registry = registry;
        this.passwords = passwords;
        this.events = events;
        this.transactions = transactions;
        this.clock = clock;
    }

    public RegisterCitizenResult execute(RegisterCitizenCommand command) {
        if (accounts.findByCui(command.cui()).isPresent()) {
            throw new CitizenAlreadyRegisteredException();
        }
        CitizenRecord citizen = registry.findByCui(command.cui()).orElseThrow(CitizenNotInRegistryException::new);
        if (!citizen.enabled()) {
            throw new CitizenNotEnabledException();
        }
        Account account = Account.citizen(new Cui(command.cui()), command.email(), passwords.hash(command.password()),
                clock.instant());
        Account saved = transactions.execute(status -> {
            Account registered = accounts.register(account);
            events.publishEvent(new AccountRegistered(registered.id(), registered.email()));
            return registered;
        });
        log.info("Cuenta ciudadana {} registrada", saved.id());
        return new RegisterCitizenResult(saved.id(), saved.cui().value(), saved.email());
    }
}
