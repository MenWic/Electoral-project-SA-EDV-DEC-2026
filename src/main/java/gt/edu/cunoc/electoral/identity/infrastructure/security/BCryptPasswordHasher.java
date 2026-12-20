package gt.edu.cunoc.electoral.identity.infrastructure.security;

import gt.edu.cunoc.electoral.identity.core.port.out.IPasswordHasher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Delega la protección de contraseñas en el codificador BCrypt configurado.
@Component
class BCryptPasswordHasher implements IPasswordHasher {
    private final PasswordEncoder encoder;

    BCryptPasswordHasher(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    @Override
    public String hash(String password) {
        return encoder.encode(password);
    }

    @Override
    public boolean matches(String password, String hash) {
        return encoder.matches(password, hash);
    }
}
