package gt.edu.cunoc.electoral.shared.security;

import gt.edu.cunoc.electoral.configuration.SecurityProperties;
import java.time.Clock;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

// Firma los tokens que validan el Gateway y los demás servicios: cuenta, rol y, si es ciudadano, su CUI
@Component
public class JwtTokenIssuer {
    private final JwtEncoder encoder;
    private final SecurityProperties properties;
    private final Clock clock;

    JwtTokenIssuer(JwtEncoder encoder, SecurityProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    public String issue(String subject, String role, String cui) {
        var now = clock.instant();
        var claims = JwtClaimsSet.builder().subject(subject).claim("role", role)
                .issuer(properties.issuer()).issuedAt(now).expiresAt(now.plus(properties.ttl()));
        if (cui != null && !cui.isBlank()) {
            claims.claim("cui", cui);
        }
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}
