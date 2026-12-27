package gt.edu.cunoc.electoral.gateway;

import jakarta.validation.constraints.NotBlank;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// La misma clave y el mismo emisor con que electoral-api firma los tokens
@Validated
@ConfigurationProperties("electoral.security")
record SecurityProperties(@NotBlank String jwtSecret, @NotBlank String issuer) {
    SecurityProperties {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT_SECRET requiere al menos 32 bytes.");
        }
    }

    @Override
    public String toString() {
        return "SecurityProperties[protegido]";
    }
}
