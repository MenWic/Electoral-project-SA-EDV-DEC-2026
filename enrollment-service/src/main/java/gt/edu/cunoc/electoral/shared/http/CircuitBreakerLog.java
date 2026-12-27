package gt.edu.cunoc.electoral.shared.http;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

// Deja en el log cada cambio de estado de un circuito: CLOSED, OPEN y HALF_OPEN
@Component
@Slf4j
class CircuitBreakerLog implements RegistryEventConsumer<CircuitBreaker> {

    @Override
    public void onEntryAddedEvent(EntryAddedEvent<CircuitBreaker> added) {
        added.getAddedEntry().getEventPublisher().onStateTransition(event -> log.warn("Circuito {}: {}",
                event.getCircuitBreakerName(), event.getStateTransition()));
    }

    // Los circuitos se definen en la configuración: no se quitan ni se reemplazan en ejecución
    @Override
    public void onEntryRemovedEvent(EntryRemovedEvent<CircuitBreaker> removed) { }

    @Override
    public void onEntryReplacedEvent(EntryReplacedEvent<CircuitBreaker> replaced) { }
}
