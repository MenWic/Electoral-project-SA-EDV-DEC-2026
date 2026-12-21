package gt.edu.cunoc.electoral.results.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Porcentaje con dos decimales. Sin base (cero papeletas o empadronados) el porcentaje es 0.00
public final class Percentage {
    private Percentage() { }

    public static BigDecimal of(long part, long total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(part * 100).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }
}
