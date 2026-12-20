package gt.edu.cunoc.electoral.results.domain;

import java.math.BigDecimal;

// Participación de un ámbito: papeletas aceptadas sobre empadronados; la abstención es el resto
public record ParticipationScope(String scopeCode, long enrolled, long ballots, BigDecimal participation,
        BigDecimal abstention) {

    public static ParticipationScope of(String scopeCode, long enrolled, long ballots) {
        long abstained = Math.max(enrolled - ballots, 0);
        return new ParticipationScope(scopeCode, enrolled, ballots, Percentage.of(ballots, enrolled),
                Percentage.of(abstained, enrolled));
    }
}
