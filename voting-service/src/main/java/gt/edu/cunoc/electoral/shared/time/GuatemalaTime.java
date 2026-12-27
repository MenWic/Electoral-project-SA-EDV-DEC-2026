package gt.edu.cunoc.electoral.shared.time;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

// El enunciado interpreta todas las fechas y horas en hora de Guatemala (UTC−6)
public final class GuatemalaTime {
    public static final ZoneId ZONE = ZoneId.of("America/Guatemala");
    private static final DateTimeFormatter READABLE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private GuatemalaTime() { }

    public static String readable(Instant instant) {
        return READABLE.format(instant.atZone(ZONE));
    }
}
