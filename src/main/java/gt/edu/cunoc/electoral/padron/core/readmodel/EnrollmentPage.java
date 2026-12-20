package gt.edu.cunoc.electoral.padron.core.readmodel;

import java.time.Instant;
import java.util.List;

// Reporte del padrón: totales del conjunto filtrado y una página del listado individual.
public record EnrollmentPage(long totalEnrolled, long totalCapacity, int page, int size, List<Row> items) {

    public long totalAvailable() {
        return totalCapacity - totalEnrolled;
    }


    public record Row(String cui, String departmentCode, String municipalityCode, String centerCode,
            String tableCode, Instant enrolledAt) {
    }
}
