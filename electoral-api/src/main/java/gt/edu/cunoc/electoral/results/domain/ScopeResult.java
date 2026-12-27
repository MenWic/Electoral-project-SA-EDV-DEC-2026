package gt.edu.cunoc.electoral.results.domain;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Resultado de un cargo en un ámbito (país, departamento o municipio). Los porcentajes se calculan sobre
// todas las papeletas del ámbito, blancos incluidos
public record ScopeResult(String scopeCode, long totalBallots, List<OptionResult> options, long blankVotes,
        BigDecimal blankPercentage) {

    public record OptionResult(Long candidacyId, String candidateNames, String partyName, String partyAcronym,
            long votes, BigDecimal percentage) { }

    public static ScopeResult of(String scopeCode, List<TallyRow> rows) {
        long total = rows.stream().mapToLong(TallyRow::votes).sum();
        long blank = rows.stream().filter(TallyRow::isBlank).mapToLong(TallyRow::votes).sum();
        Map<Long, TallyRow> byCandidacy = new LinkedHashMap<>();
        rows.stream().filter(row -> !row.isBlank()).forEach(row -> byCandidacy.merge(row.candidacyId(), row,
                (sum, next) -> new TallyRow(sum.municipalityCode(), sum.position(), sum.candidacyId(),
                        sum.candidateNames(), sum.partyName(), sum.partyAcronym(), sum.votes() + next.votes())));
        List<OptionResult> options = byCandidacy.values().stream()
                .map(row -> new OptionResult(row.candidacyId(), row.candidateNames(), row.partyName(),
                        row.partyAcronym(), row.votes(), Percentage.of(row.votes(), total)))
                .sorted(Comparator.comparingLong(OptionResult::votes).reversed()
                        .thenComparing(OptionResult::candidateNames))
                .toList();
        return new ScopeResult(scopeCode, total, options, blank, Percentage.of(blank, total));
    }
}
