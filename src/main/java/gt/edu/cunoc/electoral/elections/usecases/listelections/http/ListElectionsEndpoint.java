package gt.edu.cunoc.electoral.elections.usecases.listelections.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import gt.edu.cunoc.electoral.elections.usecases.listelections.core.ListElectionsUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// REPR: listado público de elecciones, de la más reciente a la más antigua
@RestController
@Tag(name = "Elecciones")
class ListElectionsEndpoint {
    private final ListElectionsUseCase useCase;

    ListElectionsEndpoint(ListElectionsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections")
    @Operation(summary = "Listar elecciones", description = "Pública y paginada.")
    @PreAuthorize("permitAll()")
    public List<ElectionItem> list() {
        return useCase.execute().stream().map(ListElectionsEndpoint::toItem).toList();
    }

    private static ElectionItem toItem(ElectionDetails election) {
        return new ElectionItem(election.code(), election.name(), election.status(),
                GuatemalaTime.toOffset(election.startsAt()), GuatemalaTime.toOffset(election.closesAt()),
                election.resultsPublication());
    }

    private record ElectionItem(String code, String name, String status, OffsetDateTime startsAt,
            OffsetDateTime closesAt, String resultsPublication) {
    }
}
