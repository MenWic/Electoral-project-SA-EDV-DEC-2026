package gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentFilter;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPage;
import gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.core.GetEnrollmentReportQuery;
import gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.core.GetEnrollmentReportUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// REPR: reporte paginado del padrón con totales de empadronados y capacidad, solo para administración
@RestController
@Tag(name = "Padrón")
class GetEnrollmentReportEndpoint {
    private final GetEnrollmentReportUseCase useCase;

    GetEnrollmentReportEndpoint(GetEnrollmentReportUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/enrollments")
    @Operation(summary = "Reporte del padrón",
            description = "Empadronados y capacidad disponible con filtros por departamento, municipio, centro y mesa.")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public GetEnrollmentReportResponse report(@PathVariable String electionCode,
            @RequestParam(required = false)
            @Pattern(regexp = "\\d{2}", message = "El departamento es un código de 2 dígitos") String departmentCode,
            @RequestParam(required = false)
            @Pattern(regexp = "\\d{4}", message = "El municipio es un código de 4 dígitos") String municipalityCode,
            @RequestParam(required = false) String centerCode,
            @RequestParam(required = false) String tableCode,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño mínimo de página es 1")
            @Max(value = 100, message = "El tamaño máximo de página es 100") int size) {
        var filter = new EnrollmentFilter(departmentCode, municipalityCode, centerCode, tableCode);
        EnrollmentPage result = useCase.execute(new GetEnrollmentReportQuery(electionCode, filter, page, size));
        return GetEnrollmentReportWebMapper.toResponse(result);
    }

    private record GetEnrollmentReportResponse(long totalEnrolled, long totalCapacity, long totalAvailable, int page,
            int size, List<EnrollmentRow> items) {
    }

    private record EnrollmentRow(String cui, String departmentCode, String municipalityCode, String centerCode,
            String tableCode, OffsetDateTime enrolledAt) {
    }

    private static final class GetEnrollmentReportWebMapper {
        private GetEnrollmentReportWebMapper() { }

        static GetEnrollmentReportResponse toResponse(EnrollmentPage page) {
            List<EnrollmentRow> rows = page.items().stream()
                    .map(row -> new EnrollmentRow(row.cui(), row.departmentCode(), row.municipalityCode(),
                            row.centerCode(), row.tableCode(), GuatemalaTime.toOffset(row.enrolledAt())))
                    .toList();
            return new GetEnrollmentReportResponse(page.totalEnrolled(), page.totalCapacity(), page.totalAvailable(),
                    page.page(), page.size(), rows);
        }
    }
}
