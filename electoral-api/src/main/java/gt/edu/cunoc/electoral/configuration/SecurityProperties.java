package gt.edu.cunoc.electoral.configuration;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// Clave y emisor de los tokens. HS256 exige una clave de 32 bytes o más: con menos, el servicio no arranca
@Validated
@ConfigurationProperties("electoral.security")
public record SecurityProperties(
        @NotBlank String jwtSecret,
        @NotBlank String serviceJwtSecret,
        @NotBlank String issuer,
        @DefaultValue("60m") @NotNull Duration ttl) {
    public SecurityProperties {
        requireStrong("JWT_SECRET", jwtSecret);
        requireStrong("SERVICE_JWT_SECRET", serviceJwtSecret);
        // Con la misma clave, cualquier servicio que valida usuarios podría hacerse pasar por enrollment-service
        if (jwtSecret.equals(serviceJwtSecret)) {
            throw new IllegalArgumentException("SERVICE_JWT_SECRET debe ser distinta de JWT_SECRET.");
        }
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            throw new IllegalArgumentException("La vigencia del token debe ser positiva.");
        }
    }

    private static void requireStrong(String name, String secret) {
        if (secret == null || secret.isBlank() || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException(name + " requiere al menos 32 bytes.");
        }
    }

    @Override
    public String toString() {
        return "SecurityProperties[protegido]";
    }
}
