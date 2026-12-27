package gt.edu.cunoc.electoral.shared.time;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

// El enunciado interpreta todas las fechas y horas en hora de Guatemala (UTC−6)
public final class GuatemalaTime {
    public static final ZoneId ZONE = ZoneId.of("America/Guatemala");

    private GuatemalaTime() { }

    public static OffsetDateTime toOffset(Instant instant) {
        return instant == null ? null : instant.atZone(ZONE).toOffsetDateTime();
    }

    // Mayoría de edad del enunciado: cumplió 18 años a más tardar el día (en Guatemala) de ese momento
    // Quien nació un 29 de febrero los cumple el 28 de febrero en años no bisiestos (regla de LocalDate.plusYears)
    public static boolean isAdultOn(LocalDate birthDate, Instant moment) {
        return !birthDate.plusYears(18).isAfter(moment.atZone(ZONE).toLocalDate());
    }
}
