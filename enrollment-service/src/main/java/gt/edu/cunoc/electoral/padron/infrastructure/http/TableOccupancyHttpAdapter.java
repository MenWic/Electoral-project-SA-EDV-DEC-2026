package gt.edu.cunoc.electoral.padron.infrastructure.http;

import gt.edu.cunoc.electoral.padron.core.port.out.ITableOccupancy;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentFilter;
import gt.edu.cunoc.electoral.padron.core.readmodel.TableOccupancy;
import io.github.resilience4j.retry.annotation.Retry;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

// Consulta la ocupación en electoral-api. Si no responde después de los reintentos, el reporte sigue sin ese dato
@Component
@Slf4j
class TableOccupancyHttpAdapter implements ITableOccupancy {
    private final ITableOccupancyClient client;

    TableOccupancyHttpAdapter(ITableOccupancyClient client) {
        this.client = client;
    }

    @Override
    @Retry(name = "electoral-api", fallbackMethod = "withoutOccupancy")
    public Optional<TableOccupancy> summaryOf(Long electionId, EnrollmentFilter filter) {
        return Optional.of(client.summaryOf(electionId, filter.departmentCode(), filter.municipalityCode(),
                filter.centerCode(), filter.tableCode()));
    }

    // Repite la firma del método protegido, como pide Resilience4j
    private Optional<TableOccupancy> withoutOccupancy(Long electionId, EnrollmentFilter filter,
            RuntimeException failure) {
        log.warn("Reporte sin ocupación, electoral-api no respondió: {}", failure.getClass().getSimpleName());
        return Optional.empty();
    }
}
