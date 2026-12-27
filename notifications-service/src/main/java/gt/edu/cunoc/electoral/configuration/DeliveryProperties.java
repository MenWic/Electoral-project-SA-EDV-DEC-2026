package gt.edu.cunoc.electoral.configuration;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("electoral.delivery")
public record DeliveryProperties(
        @NotNull Duration interval,
        @Min(1) int maxAttempts,
        @NotNull Duration initialDelay) {
}
