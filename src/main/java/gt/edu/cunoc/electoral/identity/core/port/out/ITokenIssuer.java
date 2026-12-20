package gt.edu.cunoc.electoral.identity.core.port.out;

// Firma de credenciales de acceso con su vigencia en segundos.
public interface ITokenIssuer {
    String issue(String subject, String role, String cui);

    long expiresIn();
}
