package gt.edu.cunoc.electoral.identity.usecases.login.core;

// Salida del caso de uso sin exponer datos en registros.
public record LoginResult(String accessToken, String tokenType, long expiresIn, String role) {
    @Override
    public String toString() {
        return "LoginResult[protegido]";
    }
}
