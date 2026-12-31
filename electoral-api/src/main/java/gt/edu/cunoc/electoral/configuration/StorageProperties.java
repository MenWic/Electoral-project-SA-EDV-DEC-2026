package gt.edu.cunoc.electoral.configuration;

import java.net.URI;
import java.time.Duration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// callTimeout: cada subida o lectura completa, con los reintentos del cliente S3
@Validated
@ConfigurationProperties("electoral.storage")
public record StorageProperties(
        @NotNull URI endpoint,
        @NotBlank String region,
        @NotBlank String accessKey,
        @NotBlank String secretKey,
        @NotBlank String bucket,
        @DefaultValue("true") boolean pathStyle,
        @NotNull Duration callTimeout) {
    @Override
    public String toString() {
        return "StorageProperties[protegido]";
    }
}
