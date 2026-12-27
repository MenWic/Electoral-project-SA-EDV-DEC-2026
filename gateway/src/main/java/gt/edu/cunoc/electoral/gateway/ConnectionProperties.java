package gt.edu.cunoc.electoral.gateway;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// maxPerService: conexiones simultáneas hacia cada instancia. maxTotal: la suma de todas. waitLimit: cuánto espera
// una petición a que se libere una. Los valores y su porqué están en application.yaml
@Validated
@ConfigurationProperties("electoral.connections")
record ConnectionProperties(@Positive int maxPerService, @Positive int maxTotal, @NotNull Duration waitLimit) {
}
