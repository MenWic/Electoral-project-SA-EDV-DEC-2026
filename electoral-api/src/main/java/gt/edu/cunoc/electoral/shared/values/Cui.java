package gt.edu.cunoc.electoral.shared.values;

import gt.edu.cunoc.electoral.shared.errors.InvalidInputException;

// Código Único de Identificación: trece dígitos. Es un dato personal, por eso no se muestra al convertirlo en texto
public record Cui(String value) {
    public static final String FORMAT = "[0-9]{13}";

    public Cui {
        if (!isValid(value)) {
            throw new InvalidInputException("El CUI debe tener 13 dígitos.");
        }
    }

    public static boolean isValid(String value) {
        return value != null && value.matches(FORMAT);
    }

    @Override
    public String toString() {
        return "Cui[protegido]";
    }
}
