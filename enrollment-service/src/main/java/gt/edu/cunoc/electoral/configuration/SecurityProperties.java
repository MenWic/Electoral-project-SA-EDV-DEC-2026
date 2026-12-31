package gt.edu.cunoc.electoral.configuration;

import jakarta.validation.constraints.NotBlank;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// Dos claves: con una valida el token de las personas y con la otra firma el suyo ante electoral-api
@Validated
@ConfigurationProperties("electoral.security")
public record SecurityProperties(
        @NotBlank String jwtSecret,
        @NotBlank String serviceJwtSecret,
        @NotBlank String issuer) {
    public SecurityProperties {
        requireStrong("JWT_SECRET", jwtSecret);
        requireStrong("SERVICE_JWT_SECRET", serviceJwtSecret);
        if (jwtSecret.equals(serviceJwtSecret)) {
            throw new IllegalArgumentException("SERVICE_JWT_SECRET debe ser distinta de JWT_SECRET.");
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
