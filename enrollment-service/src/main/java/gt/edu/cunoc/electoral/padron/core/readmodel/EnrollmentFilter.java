package gt.edu.cunoc.electoral.padron.core.readmodel;

import java.util.Locale;

// Filtros opcionales del reporte del padrón; null = sin filtro. Los códigos de centro y mesa se guardan en mayúsculas
public record EnrollmentFilter(String departmentCode, String municipalityCode, String centerCode,
        String tableCode) {

    public EnrollmentFilter {
        centerCode = upper(centerCode);
        tableCode = upper(tableCode);
    }

    private static String upper(String code) {
        return code == null ? null : code.strip().toUpperCase(Locale.ROOT);
    }
}
