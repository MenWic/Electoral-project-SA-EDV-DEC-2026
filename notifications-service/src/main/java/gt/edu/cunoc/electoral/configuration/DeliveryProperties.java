package gt.edu.cunoc.electoral.configuration;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// Envío de correos: cada cuánto se buscan pendientes, cuánto se aparta cada uno para enviarlo, cuántos intentos se hacen
// y la primera espera, que se duplica
@Validated
@ConfigurationProperties("electoral.delivery")
public record DeliveryProperties(
        @NotNull Duration interval,
        @NotNull Duration claimTime,
        @Min(1) int maxAttempts,
        @NotNull Duration initialDelay) {
}
