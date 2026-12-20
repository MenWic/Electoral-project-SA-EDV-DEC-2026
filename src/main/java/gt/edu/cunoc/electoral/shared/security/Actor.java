package gt.edu.cunoc.electoral.shared.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

// Quién hace la petición, tomado siempre del token y nunca del cuerpo.
public record Actor(Long accountId, String role, String cui) {

    public static Actor from(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken token)) {
            throw new IllegalStateException("La petición no trae un token JWT");
        }
        var jwt = token.getToken();
        return new Actor(Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("role"), jwt.getClaimAsString("cui"));
    }

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
