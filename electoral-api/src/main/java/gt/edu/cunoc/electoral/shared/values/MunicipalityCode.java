package gt.edu.cunoc.electoral.shared.values;

import gt.edu.cunoc.electoral.shared.errors.InvalidInputException;

// Código de municipio de RENAP: cuatro dígitos, y los dos primeros son su departamento
public record MunicipalityCode(String value) {
    public static final String FORMAT = "[0-9]{4}";

    public MunicipalityCode {
        if (!isValid(value)) {
            throw new InvalidInputException("El municipio es un código de 4 dígitos de RENAP.");
        }
    }

    // Para lo que puede no llevar municipio, como la presidencia
    public static MunicipalityCode ofNullable(String value) {
        return value == null ? null : new MunicipalityCode(value);
    }

    public static boolean isValid(String value) {
        return value != null && value.matches(FORMAT);
    }
}
