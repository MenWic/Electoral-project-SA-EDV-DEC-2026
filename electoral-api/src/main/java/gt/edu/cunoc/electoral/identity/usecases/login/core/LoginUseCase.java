package gt.edu.cunoc.electoral.identity.usecases.login.core;

import gt.edu.cunoc.electoral.identity.core.exception.InvalidCredentialsException;
import gt.edu.cunoc.electoral.identity.core.port.out.IAccountRepository;
import gt.edu.cunoc.electoral.identity.core.port.out.IPasswordHasher;
import gt.edu.cunoc.electoral.identity.core.port.out.ITokenIssuer;
import gt.edu.cunoc.electoral.identity.domain.Account;
import gt.edu.cunoc.electoral.shared.values.Cui;
import org.springframework.stereotype.Service;

// Inicia sesión con CUI o usuario y toma los atributos del token de la cuenta
// Cuenta inexistente y contraseña equivocada dan el mismo error, para no revelar qué cuentas existen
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
        Account account = (Cui.isValid(identifier) ? accounts.findByCui(identifier)
                : accounts.findByUsername(identifier)).orElseThrow(InvalidCredentialsException::new);
        if (!passwords.matches(command.password(), account.passwordHash())) {
            throw new InvalidCredentialsException();
        }
        String role = account.role().name();
        String token = tokens.issue(account.id().toString(), role,
                account.cui() == null ? null : account.cui().value());
        return new LoginResult(token, "Bearer", tokens.expiresIn(), role);
    }
}
