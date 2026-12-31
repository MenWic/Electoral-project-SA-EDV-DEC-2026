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
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @ApiResponse(responseCode = "200", description = "Totales y empadronados de la página")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public GetEnrollmentReportResponse report(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Parameter(description = "Departamento, código RENAP de 2 dígitos", example = "01")
            @RequestParam(required = false)
            @Pattern(regexp = "\\d{2}", message = "El departamento es un código de 2 dígitos") String departmentCode,
            @Parameter(description = "Municipio, código RENAP de 4 dígitos", example = "0101")
            @RequestParam(required = false)
            @Pattern(regexp = MunicipalityCode.FORMAT, message = "El municipio es un código de 4 dígitos")
            String municipalityCode,
            @Parameter(description = "Código del centro de votación", example = "C-0101-01")
            @RequestParam(required = false) String centerCode,
            @Parameter(description = "Código de la mesa dentro de su centro", example = "M-01")
            @RequestParam(required = false) String tableCode,
            @Parameter(description = "Página, desde 0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @Parameter(description = "Elementos por página, de 1 a 100")
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño mínimo de página es 1")
            @Max(value = 100, message = "El tamaño máximo de página es 100") int size) {
        var filter = new EnrollmentFilter(departmentCode, municipalityCode, centerCode, tableCode);
        var query = new GetEnrollmentReportQuery(electionCode, filter, page, size);
        GetEnrollmentReportResult result = useCase.execute(query);
        return GetEnrollmentReportWebMapper.toResponse(result);
    }

    private record GetEnrollmentReportResponse(
            @Schema(description = "Empadronados que cumplen los filtros", example = "42") long totalEnrolled,
            @Schema(description = "false: no se pudo consultar y la capacidad va sin valor", example = "true")
            boolean occupancyKnown,
            @Schema(description = "Lugares en las mesas filtradas; nulo si no se conoce",
                    example = "300", nullable = true)
            Long totalCapacity,
            @Schema(description = "Lugares libres; nulo si no se conoce", example = "257", nullable = true)
            Long totalAvailable,
            @Schema(description = "Página devuelta", example = "0") int page,
            @Schema(description = "Elementos por página", example = "20") int size,
            @Schema(description = "Empadronados de la página") List<EnrollmentRow> items) {
    }

    private record EnrollmentRow(
            @Schema(description = "CUI, 13 dígitos", example = "1234567890101") String cui,
            @Schema(description = "Departamento, código RENAP de 2 dígitos", example = "01") String departmentCode,
            @Schema(description = "Municipio, código RENAP de 4 dígitos", example = "0101") String municipalityCode,
            @Schema(description = "Código del centro de votación", example = "C-0101-01") String centerCode,
            @Schema(description = "Código de la mesa dentro de su centro", example = "M-01") String tableCode,
            @Schema(description = "Momento del empadronamiento, hora de Guatemala",
                    example = "2027-05-20T09:15:02-06:00")
            OffsetDateTime enrolledAt) {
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
