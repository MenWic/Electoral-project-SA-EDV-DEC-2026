package gt.edu.cunoc.electoral.padron.core.readmodel;

import java.time.Instant;
import java.util.List;

// Una página del listado individual del padrón y el total de empadronados que cumplen los filtros
public record EnrollmentPage(long totalEnrolled, int page, int size, List<Row> items) {

    public record Row(String cui, String departmentCode, String municipalityCode, String centerCode,
            String tableCode, Instant enrolledAt) {
    }
}
