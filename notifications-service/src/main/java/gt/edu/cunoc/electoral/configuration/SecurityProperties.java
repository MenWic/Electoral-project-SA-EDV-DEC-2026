package gt.edu.cunoc.electoral.configuration;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// Clave y emisor de los tokens. HS256 exige una clave de 32 bytes o más: con menos, el servicio no arranca
@Validated
@ConfigurationProperties("electoral.security")
public record SecurityProperties(
        @NotBlank String jwtSecret,
        @NotBlank String issuer) {
    public SecurityProperties {
        if (jwtSecret == null || jwtSecret.isBlank()
                || jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT_SECRET requiere al menos 32 bytes.");
        }
    }
    @Override
    public String toString() {
        return "SecurityProperties[protegido]";
    }
}
