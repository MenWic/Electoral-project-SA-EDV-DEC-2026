package gt.edu.cunoc.electoral.shared.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import gt.edu.cunoc.electoral.configuration.SecurityProperties;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

// Credencial de este servicio ante otro. Dura un minuto y vale para un solo destino: si se filtra, sirve poco
// No se reenvía el token del ciudadano: quien llama es el servicio, también cuando compensa sin nadie presente
@Component
public class ServiceTokenIssuer {
    private static final Duration TTL = Duration.ofMinutes(1);

    private final JwtEncoder encoder;
    private final String thisService;
    private final Clock clock;

    ServiceTokenIssuer(SecurityProperties properties, @Value("${spring.application.name}") String thisService,
            Clock clock) {
        this.encoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(properties.serviceJwtSecret().getBytes(StandardCharsets.UTF_8)));
        this.thisService = thisService;
        this.clock = clock;
    }

    public String issueFor(String targetService) {
        Instant now = clock.instant();
        var claims = JwtClaimsSet.builder().issuer(thisService).subject(thisService)
                .audience(List.of(targetService)).claim("role", "SERVICE")
                .issuedAt(now).expiresAt(now.plus(TTL)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
