package gt.edu.cunoc.electoral.shared.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

// Quién hace la petición, tomado siempre del token y nunca del cuerpo
// Votación solo toma la cuenta: el CUI que viaja en el token no entra a sus casos de uso
public record Actor(Long accountId) {

    public static Actor from(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken token)) {
            throw new IllegalStateException("La petición no trae un token JWT");
        }
        return new Actor(Long.valueOf(token.getToken().getSubject()));
    }
}
