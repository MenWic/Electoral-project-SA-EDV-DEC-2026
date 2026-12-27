package gt.edu.cunoc.electoral.identity.usecases.registercitizen.core;

// Salida del caso de uso sin exponer datos en registros
public record RegisterCitizenResult(Long id, String cui, String email) {
    @Override
    public String toString() {
        return "RegisterCitizenResult[protegido]";
    }
}
