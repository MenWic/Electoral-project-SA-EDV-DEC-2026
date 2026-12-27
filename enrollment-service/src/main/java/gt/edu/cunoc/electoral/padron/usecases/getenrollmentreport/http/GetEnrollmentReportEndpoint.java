package gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentFilter;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPage;
import gt.edu.cunoc.electoral.padron.core.readmodel.TableOccupancy;
import gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.core.GetEnrollmentReportQuery;
import gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.core.GetEnrollmentReportResult;
import gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.core.GetEnrollmentReportUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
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
            description = "Empadronados y capacidad con filtros por departamento, municipio, centro y mesa. Un lugar "
                    + "reservado cuenta como ocupado. Si no se pudo consultar la ocupación, occupancyKnown es false.")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public GetEnrollmentReportResponse report(@PathVariable String electionCode,
            @RequestParam(required = false)
            @Pattern(regexp = "\\d{2}", message = "El departamento es un código de 2 dígitos") String departmentCode,
            @RequestParam(required = false)
            @Pattern(regexp = MunicipalityCode.FORMAT, message = "El municipio es un código de 4 dígitos")
            String municipalityCode,
            @RequestParam(required = false) String centerCode,
            @RequestParam(required = false) String tableCode,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño mínimo de página es 1")
            @Max(value = 100, message = "El tamaño máximo de página es 100") int size) {
        var filter = new EnrollmentFilter(departmentCode, municipalityCode, centerCode, tableCode);
        var query = new GetEnrollmentReportQuery(electionCode, filter, page, size);
        GetEnrollmentReportResult result = useCase.execute(query);
        return GetEnrollmentReportWebMapper.toResponse(result);
    }

    private record GetEnrollmentReportResponse(
            @Schema(example = "42") long totalEnrolled,
            @Schema(description = "false: no se pudo consultar y la capacidad va sin valor") boolean occupancyKnown,
            @Schema(example = "300", nullable = true) Long totalCapacity,
            @Schema(example = "257", nullable = true) Long totalAvailable,
            int page, int size, List<EnrollmentRow> items) {
    }

    private record EnrollmentRow(String cui, String departmentCode, String municipalityCode, String centerCode,
            String tableCode, OffsetDateTime enrolledAt) {
    }

    private static final class GetEnrollmentReportWebMapper {
        private GetEnrollmentReportWebMapper() { }

        static GetEnrollmentReportResponse toResponse(GetEnrollmentReportResult result) {
            EnrollmentPage page = result.page();
            List<EnrollmentRow> rows = page.items().stream()
                    .map(row -> new EnrollmentRow(row.cui(), row.departmentCode(), row.municipalityCode(),
                            row.centerCode(), row.tableCode(), GuatemalaTime.toOffset(row.enrolledAt())))
                    .toList();
            return new GetEnrollmentReportResponse(page.totalEnrolled(), result.occupancy().isPresent(),
                    result.occupancy().map(TableOccupancy::capacity).orElse(null),
                    result.occupancy().map(TableOccupancy::available).orElse(null), page.page(), page.size(), rows);
        }
    }
}
