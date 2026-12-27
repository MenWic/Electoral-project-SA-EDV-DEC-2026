package gt.edu.cunoc.electoral.gateway;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

// Firma tokens reales con la clave ficticia de src/test/resources/application-test.yaml
final class TestTokens {
    private static final String SECRET = "ficticio-para-pruebas-sin-valor-real-12345";

    private TestTokens() {}

    static String valid() {
        return bearer("electoral-api", SECRET, Duration.ofMinutes(5));
    }

    static String expired() {
        return bearer("electoral-api", SECRET, Duration.ofMinutes(-10));
    }

    static String fromAnotherIssuer() {
        return bearer("otro-emisor", SECRET, Duration.ofMinutes(5));
    }

    static String signedWithAnotherKey() {
        return bearer("electoral-api", "otra-clave-ficticia-de-mas-de-32-bytes-000", Duration.ofMinutes(5));
    }

    private static String bearer(String issuer, String secret, Duration validity) {
        var expiresAt = Instant.now().plus(validity);
        var claims = JwtClaimsSet.builder().issuer(issuer).subject("ciudadano")
                .issuedAt(expiresAt.minus(Duration.ofHours(1))).expiresAt(expiresAt).build();
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(secret.getBytes(StandardCharsets.UTF_8)));
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return "Bearer " + encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
