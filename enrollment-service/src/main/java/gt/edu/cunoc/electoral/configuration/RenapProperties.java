package gt.edu.cunoc.electoral.configuration;

import java.net.URI;
import java.time.Duration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("electoral.renap")
public record RenapProperties(
        @NotNull URI baseUrl,
        @NotBlank String clientId,
        @NotBlank String clientSecret,
        @NotBlank String scope,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout) {
    @Override
    public String toString() {
        return "RenapProperties[protegido]";
    }
}
