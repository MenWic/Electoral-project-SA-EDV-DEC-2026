package gt.edu.cunoc.electoral.configuration;

import java.time.Duration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("electoral.security")
public record SecurityProperties(
        @NotBlank String jwtSecret,
        @NotBlank String issuer,
        @DefaultValue("60m") @NotNull Duration ttl) {
    public SecurityProperties {
        if (jwtSecret == null || jwtSecret.isBlank()
                || jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT_SECRET requiere al menos 32 bytes.");
        }
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            throw new IllegalArgumentException("La vigencia del token debe ser positiva.");
        }
    }
    @Override
    public String toString() {
        return "SecurityProperties[protegido]";
    }
}
