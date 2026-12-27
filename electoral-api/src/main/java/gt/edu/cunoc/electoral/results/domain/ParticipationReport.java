package gt.edu.cunoc.electoral.results.domain;

import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Predicate;

// Participación nacional, departamental y municipal a partir de los conteos por municipio
public record ParticipationReport(ParticipationScope national, List<ParticipationScope> departments,
        List<ParticipationScope> municipalities) {

    public static ParticipationReport from(Map<String, Long> enrolledByMunicipality,
            Map<String, Long> ballotsByMunicipality) {
        return new ParticipationReport(
                sum(ElectionResults.NATIONAL, enrolledByMunicipality, ballotsByMunicipality, code -> true),
                byScope(enrolledByMunicipality, ballotsByMunicipality, code -> code.substring(0, 2)),
                byScope(enrolledByMunicipality, ballotsByMunicipality, Function.identity()));
    }

    private static List<ParticipationScope> byScope(Map<String, Long> enrolled, Map<String, Long> ballots,
            Function<String, String> scopeOf) {
        return new TreeSet<>(enrolled.keySet().stream().map(scopeOf).toList()).stream()
                .map(scope -> sum(scope, enrolled, ballots, code -> scopeOf.apply(code).equals(scope)))
                .toList();
    }

    private static ParticipationScope sum(String scope, Map<String, Long> enrolled, Map<String, Long> ballots,
            Predicate<String> inScope) {
        long totalEnrolled = enrolled.entrySet().stream().filter(entry -> inScope.test(entry.getKey()))
                .mapToLong(Map.Entry::getValue).sum();
        long totalBallots = ballots.entrySet().stream().filter(entry -> inScope.test(entry.getKey()))
                .mapToLong(Map.Entry::getValue).sum();
        return ParticipationScope.of(scope, totalEnrolled, totalBallots);
    }
}
