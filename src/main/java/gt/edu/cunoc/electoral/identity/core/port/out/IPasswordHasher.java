package gt.edu.cunoc.electoral.identity.core.port.out;

// Protección y verificación de contraseñas.
public interface IPasswordHasher {
    String hash(String password);

    boolean matches(String password, String hash);
}
