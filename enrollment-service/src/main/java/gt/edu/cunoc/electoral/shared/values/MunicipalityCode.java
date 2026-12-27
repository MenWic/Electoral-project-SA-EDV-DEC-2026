package gt.edu.cunoc.electoral.shared.values;

// Código de municipio de RENAP: cuatro dígitos, y los dos primeros son su departamento
public record MunicipalityCode(String value) {
    public static final String FORMAT = "[0-9]{4}";

    public MunicipalityCode {
        if (!isValid(value)) {
            throw new IllegalArgumentException("El municipio es un código de 4 dígitos de RENAP.");
        }
    }

    public static boolean isValid(String value) {
        return value != null && value.matches(FORMAT);
    }
}
