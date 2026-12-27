package gt.edu.cunoc.electoral.civilregistry.infrastructure.renap;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.Department;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ITerritoryCatalog;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.Municipality;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.RegistryUnavailableException;
import gt.edu.cunoc.electoral.configuration.RenapProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

// Carga cada catálogo bajo demanda y conserva la última copia válida ante fallos
@Component
@Slf4j
class RenapTerritoryCatalog implements ITerritoryCatalog {
    private final Catalog<Department> departments;
    private final Catalog<Municipality> municipalities;

    RenapTerritoryCatalog(RenapClient client, RenapProperties properties, Clock clock) {
        departments = new Catalog<>(clock, properties, () ->
                client.request("/v1/departments", null, Department[].class));
        municipalities = new Catalog<>(clock, properties, () ->
                client.request("/v1/municipalities", null, Municipality[].class));
    }

    @Override
    public List<Department> departments() {
        return departments.values();
    }

    @Override
    public List<Municipality> municipalitiesOf(String departmentCode) {
        return municipalities.values().stream().filter(m -> departmentCode.equals(m.departmentCode())).toList();
    }

    @Override
    public Optional<Municipality> findMunicipality(String code) {
        return municipalities.values().stream().filter(m -> code.equals(m.code())).findFirst();
    }

    // Cada recurso tiene vencimiento y exclusión mutua independientes
    private static final class Catalog<T> {
        private final Clock clock;
        private final RenapProperties limits;
        private final Supplier<T[]> load;
        private final ReentrantLock lock = new ReentrantLock();
        private List<T> snapshot;
        private Instant expires;

        private Catalog(Clock clock, RenapProperties limits, Supplier<T[]> load) {
            this.clock = clock;
            this.limits = limits;
            this.load = load;
        }

        List<T> values() {
            lock.lock();
            try {
                if (snapshot == null || !clock.instant().isBefore(expires)) {
                    snapshot = List.of(load.get());
                    expires = clock.instant().plus(limits.catalogTtl());
                }
                return snapshot;
            } catch (RegistryUnavailableException unavailable) {
                if (snapshot == null) {
                    throw unavailable;
                }
                // Sin esta pausa, cada solicitud repetiría la espera mientras RENAP siga caído
                expires = clock.instant().plus(limits.catalogRetryDelay());
                log.warn("RENAP no disponible, se conserva el catálogo vencido");
                return snapshot;
            } finally {
                lock.unlock();
            }
        }
    }
}
