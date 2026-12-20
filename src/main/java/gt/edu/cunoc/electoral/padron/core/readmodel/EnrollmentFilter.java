package gt.edu.cunoc.electoral.padron.core.readmodel;

// Filtros opcionales del reporte del padrón; null = sin filtro.
public record EnrollmentFilter(String departmentCode, String municipalityCode, String centerCode,
        String tableCode) {
}
