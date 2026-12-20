package gt.edu.cunoc.electoral.identity.usecases.registercitizen.core;

// Entrada del caso de uso, con representación protegida
public record RegisterCitizenCommand(String cui, String email, String password) {
    @Override
    public String toString() {
        return "RegisterCitizenCommand[protegido]";
    }
}
