package gt.edu.cunoc.electoral.configuration;

import java.net.URI;
import java.time.Duration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// tokenWait: cuánto espera una consulta a que otra termine de renovar el token
// catalogRetryDelay: tras un fallo, cuánto se usa el catálogo vencido antes de volver a pedirlo
@Validated
@ConfigurationProperties("electoral.renap")
public record RenapProperties(
        @NotNull URI baseUrl,
        @NotBlank String clientId,
        @NotBlank String clientSecret,
        @NotBlank String scope,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout,
        @NotNull Duration tokenWait,
        @NotNull Duration catalogTtl,
        @NotNull Duration catalogRetryDelay) {
    @Override
    public String toString() {
        return "RenapProperties[protegido]";
    }
}
