package gt.edu.cunoc.electoral.identity.infrastructure.security;

import gt.edu.cunoc.electoral.configuration.SecurityProperties;
import gt.edu.cunoc.electoral.identity.core.port.out.ITokenIssuer;
import gt.edu.cunoc.electoral.shared.security.JwtTokenIssuer;
import org.springframework.stereotype.Component;

// Firma con la misma configuración de vigencia que se comunica al cliente.
@Component
class JwtAccessTokenIssuer implements ITokenIssuer {
    private final JwtTokenIssuer issuer;
    private final SecurityProperties properties;

    JwtAccessTokenIssuer(JwtTokenIssuer issuer, SecurityProperties properties) {
        this.issuer = issuer;
        this.properties = properties;
    }

    @Override
    public String issue(String subject, String role, String cui) {
        return issuer.issue(subject, role, cui);
    }

    @Override
    public long expiresIn() {
        return properties.ttl().toSeconds();
    }
}
