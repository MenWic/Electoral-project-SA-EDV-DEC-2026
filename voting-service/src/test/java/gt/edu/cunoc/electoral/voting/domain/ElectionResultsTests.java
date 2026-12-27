package gt.edu.cunoc.electoral.voting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ElectionResultsTests {

    @Test
    void computesPercentagesOverAllBallotsIncludingBlanks() {
        var result = ScopeResult.of("0101", List.of(
                option("0101", 1L, "Ana", 2), option("0101", 2L, "Marta", 0),
                blank("0101", 1)));

        assertThat(result.totalBallots()).isEqualTo(3);
        assertThat(result.options()).extracting(ScopeResult.OptionResult::candidateNames,
                ScopeResult.OptionResult::percentage)
                .containsExactly(tuple("Ana", new BigDecimal("66.67")),
                        tuple("Marta", new BigDecimal("0.00")));
        assertThat(result.blankPercentage()).isEqualTo(new BigDecimal("33.33"));
    }

    @Test
    void addsUpMunicipalRowsForHigherLevels() {
        var results = ElectionResults.from(List.of(
                option("0101", 1L, "Ana", 2), blank("0101", 0),
                option("0102", 1L, "Ana", 1), blank("0102", 1),
                option("0901", 1L, "Ana", 4), blank("0901", 0)));

        assertThat(results.presidencyNational().totalBallots()).isEqualTo(8);
        assertThat(results.presidencyNational().options().getFirst().votes()).isEqualTo(7);
        assertThat(results.presidencyByDepartment()).extracting(ScopeResult::scopeCode, ScopeResult::totalBallots)
                .containsExactly(tuple("01", 4L),
                        tuple("09", 4L));
        assertThat(results.presidencyByMunicipality()).hasSize(3);
    }

    @Test
    void reportsZeroPercentagesWhenAScopeHasNoBallots() {
        var result = ScopeResult.of("0101", List.of(option("0101", 1L, "Ana", 0),
                blank("0101", 0)));

        assertThat(result.blankPercentage()).isEqualTo(new BigDecimal("0.00"));
        assertThat(result.options().getFirst().percentage()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void participationAndAbstentionByLevel() {
        var report = ParticipationReport.from(Map.of("0101", 3L, "0901", 1L), Map.of("0101", 2L));

        assertThat(report.national().participation()).isEqualTo(new BigDecimal("50.00"));
        assertThat(report.national().abstention()).isEqualTo(new BigDecimal("50.00"));
        assertThat(report.departments()).extracting(ParticipationScope::scopeCode).containsExactly("01", "09");
        assertThat(report.municipalities().get(1).ballots()).isZero();
    }

    private static TallyRow blank(String municipality, long votes) {
        return TallyRow.blank(new MunicipalityCode(municipality), Position.PRESIDENCIA, votes);
    }

    private static TallyRow option(String municipality, Long candidacy, String names, long votes) {
        return new TallyRow(new MunicipalityCode(municipality), Position.PRESIDENCIA, candidacy, names,
                "Partido", "P", votes);
    }
}
