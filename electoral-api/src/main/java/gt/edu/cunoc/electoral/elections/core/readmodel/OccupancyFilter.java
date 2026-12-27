package gt.edu.cunoc.electoral.elections.core.readmodel;

// Filtros territoriales opcionales de la ocupación; null = sin filtro
public record OccupancyFilter(String departmentCode, String municipalityCode, String centerCode, String tableCode) {
}
