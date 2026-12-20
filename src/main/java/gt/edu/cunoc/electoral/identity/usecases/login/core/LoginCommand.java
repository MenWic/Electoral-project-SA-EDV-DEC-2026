package gt.edu.cunoc.electoral.identity.usecases.login.core;

// Entrada del caso de uso, con representación protegida.
public record LoginCommand(String identifier, String password) {
    @Override
    public String toString() {
        return "LoginCommand[protegido]";
    }
}
