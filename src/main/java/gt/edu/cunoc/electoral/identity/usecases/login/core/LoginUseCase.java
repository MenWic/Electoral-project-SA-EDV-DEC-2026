package gt.edu.cunoc.electoral.identity.usecases.login.core;

import gt.edu.cunoc.electoral.identity.core.exception.InvalidCredentialsException;
import gt.edu.cunoc.electoral.identity.core.port.out.IAccountRepository;
import gt.edu.cunoc.electoral.identity.core.port.out.IPasswordHasher;
import gt.edu.cunoc.electoral.identity.core.port.out.ITokenIssuer;
import gt.edu.cunoc.electoral.identity.domain.Account;
import org.springframework.stereotype.Service;

// Inicia sesión con CUI o usuario y toma los atributos del token de la cuenta.
@Service
public class LoginUseCase {
    private final IAccountRepository accounts;
    private final IPasswordHasher passwords;
    private final ITokenIssuer tokens;

    public LoginUseCase(IAccountRepository accounts, IPasswordHasher passwords, ITokenIssuer tokens) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    public LoginResult execute(LoginCommand command) {
        String identifier = command.identifier();
        Account account = (identifier.matches("[0-9]{13}") ? accounts.findByCui(identifier)
                : accounts.findByUsername(identifier)).orElseThrow(InvalidCredentialsException::new);
        if (!passwords.matches(command.password(), account.passwordHash())) {
            throw new InvalidCredentialsException();
        }
        String role = account.role().name();
        String token = tokens.issue(account.id().toString(), role, account.cui());
        return new LoginResult(token, "Bearer", tokens.expiresIn(), role);
    }
}
