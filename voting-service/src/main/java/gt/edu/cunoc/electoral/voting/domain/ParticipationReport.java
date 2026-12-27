package gt.edu.cunoc.electoral.voting.domain;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

// Participación nacional, departamental y municipal a partir de los conteos por municipio
public record ParticipationReport(ParticipationScope national, List<ParticipationScope> departments,
        List<ParticipationScope> municipalities) {

    public static ParticipationReport from(Map<String, Long> enrolledByMunicipality,
            Map<String, Long> ballotsByMunicipality) {
        return new ParticipationReport(
                ParticipationScope.of(ElectionResults.NATIONAL, total(enrolledByMunicipality),
                        total(ballotsByMunicipality)),
                byScope(enrolledByMunicipality, ballotsByMunicipality,
                        code -> new MunicipalityCode(code).departmentCode()),
                byScope(enrolledByMunicipality, ballotsByMunicipality, Function.identity()));
    }

    private static List<ParticipationScope> byScope(Map<String, Long> enrolled, Map<String, Long> ballots,
            Function<String, String> scopeOf) {
        Map<String, Long> ballotsByScope = sumByScope(ballots, scopeOf);
        return sumByScope(enrolled, scopeOf).entrySet().stream()
                .map(scope -> ParticipationScope.of(scope.getKey(), scope.getValue(),
                        ballotsByScope.getOrDefault(scope.getKey(), 0L)))
                .toList();
    }

    private static Map<String, Long> sumByScope(Map<String, Long> byMunicipality, Function<String, String> scopeOf) {
        return byMunicipality.entrySet().stream().collect(Collectors.groupingBy(
                entry -> scopeOf.apply(entry.getKey()), TreeMap::new, Collectors.summingLong(Map.Entry::getValue)));
    }

    private static long total(Map<String, Long> byMunicipality) {
        return byMunicipality.values().stream().mapToLong(Long::longValue).sum();
    }
}
