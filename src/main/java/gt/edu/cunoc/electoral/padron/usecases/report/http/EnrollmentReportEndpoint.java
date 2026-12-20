package gt.edu.cunoc.electoral.padron.usecases.report.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentFilter;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPage;
import gt.edu.cunoc.electoral.padron.usecases.report.core.EnrollmentReportQuery;
import gt.edu.cunoc.electoral.padron.usecases.report.core.EnrollmentReportUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class EnrollmentReportEndpoint {
    private final EnrollmentReportUseCase useCase;

    EnrollmentReportEndpoint(EnrollmentReportUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/enrollments")
    @PreAuthorize("hasRole('ADMIN')")
    public EnrollmentReportResponse report(@PathVariable String electionCode,
            @RequestParam(required = false) String departmentCode,
            @RequestParam(required = false) String municipalityCode,
            @RequestParam(required = false) String centerCode,
            @RequestParam(required = false) String tableCode,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño mínimo de página es 1")
            @Max(value = 100, message = "El tamaño máximo de página es 100") int size) {
        var filter = new EnrollmentFilter(departmentCode, municipalityCode, centerCode, tableCode);
        EnrollmentPage result = useCase.execute(new EnrollmentReportQuery(electionCode, filter, page, size));
        return EnrollmentReportWebMapper.toResponse(result);
    }

    private record EnrollmentReportResponse(long totalEnrolled, long totalCapacity, long totalItems, int page,
            int size, List<EnrollmentRow> items) {
    }

    private record EnrollmentRow(String cui, String departmentCode, String municipalityCode, String centerCode,
            String tableCode, OffsetDateTime enrolledAt) {
    }

    private static final class EnrollmentReportWebMapper {
        private EnrollmentReportWebMapper() { }

        static EnrollmentReportResponse toResponse(EnrollmentPage page) {
            List<EnrollmentRow> rows = page.items().stream()
                    .map(row -> new EnrollmentRow(row.cui(), row.departmentCode(), row.municipalityCode(),
                            row.centerCode(), row.tableCode(), GuatemalaTime.toOffset(row.enrolledAt())))
                    .toList();
            return new EnrollmentReportResponse(page.totalEnrolled(), page.totalCapacity(), page.totalItems(),
                    page.page(), page.size(), rows);
        }
    }
}
