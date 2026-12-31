package gt.edu.cunoc.electoral.voting.domain;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

// Resultados del escrutinio por cargo y ámbito: presidencia nacional, departamental y municipal;
// alcaldía solo municipal. Los niveles superiores se obtienen sumando las filas municipales
public record ElectionResults(ScopeResult presidencyNational, List<ScopeResult> presidencyByDepartment,
        List<ScopeResult> presidencyByMunicipality, List<ScopeResult> mayorByMunicipality) {

    public static final String NATIONAL = "GT";

    public static ElectionResults from(List<TallyRow> rows) {
        List<TallyRow> presidency = rows.stream().filter(row -> row.position() == Position.PRESIDENCIA).toList();
        List<TallyRow> mayor = rows.stream().filter(row -> row.position() == Position.ALCALDIA).toList();
        return new ElectionResults(ScopeResult.of(NATIONAL, presidency),
                byScope(presidency, TallyRow::departmentCode),
                byScope(presidency, row -> row.municipalityCode().value()),
                byScope(mayor, row -> row.municipalityCode().value()));
    }

    private static List<ScopeResult> byScope(List<TallyRow> rows, Function<TallyRow, String> scope) {
        Map<String, List<TallyRow>> grouped = rows.stream()
                .collect(Collectors.groupingBy(scope, TreeMap::new, Collectors.toList()));
        return grouped.entrySet().stream().map(entry -> ScopeResult.of(entry.getKey(), entry.getValue())).toList();
    }
}
