package gt.edu.cunoc.electoral.identity.usecases.registercitizen.core;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.identity.core.exception.CitizenAlreadyRegisteredException;
import gt.edu.cunoc.electoral.identity.core.exception.CitizenNotEnabledException;
import gt.edu.cunoc.electoral.identity.core.exception.CitizenNotInRegistryException;
import gt.edu.cunoc.electoral.identity.core.port.out.IAccountRepository;
import gt.edu.cunoc.electoral.identity.core.port.out.IPasswordHasher;
import gt.edu.cunoc.electoral.identity.domain.Account;
import java.time.Clock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

// Valida la identidad antes de abrir la transacción de escritura del repositorio
@Service
@Slf4j
public class RegisterCitizenUseCase {
    private final IAccountRepository accounts;
    private final ICitizenRegistry registry;
    private final IPasswordHasher passwords;
    private final Clock clock;

    public RegisterCitizenUseCase(IAccountRepository accounts, ICitizenRegistry registry,
            IPasswordHasher passwords, Clock clock) {
        this.accounts = accounts;
        this.registry = registry;
        this.passwords = passwords;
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
        Account saved = accounts.register(Account.citizen(command.cui(), command.email(),
                passwords.hash(command.password()), clock.instant()));
        log.info("Cuenta ciudadana {} registrada", saved.id());
        return new RegisterCitizenResult(saved.id(), saved.cui(), saved.email());
    }
}
