package gt.edu.cunoc.electoral;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

// Tokens para MockMvc con los mismos claims que emite JwtTokenIssuer (sub = id de cuenta, role, cui)
public final class TestTokens {
    private TestTokens() { }

    public static RequestPostProcessor admin(long accountId) {
        return token(accountId, "ADMIN", null);
    }

    public static RequestPostProcessor reviewer(long accountId) {
        return token(accountId, "REVIEWER", null);
    }

    public static RequestPostProcessor citizen(long accountId, String cui) {
        return token(accountId, "CITIZEN", cui);
    }

    public static RequestPostProcessor service() {
        return jwt().jwt(claims -> claims.subject("enrollment-service").claim("role", "SERVICE"))
                .authorities(new SimpleGrantedAuthority("ROLE_SERVICE"));
    }

    private static RequestPostProcessor token(long accountId, String role, String cui) {
        return jwt().jwt(claims -> {
            claims.subject(String.valueOf(accountId)).claim("role", role);
            if (cui != null) {
                claims.claim("cui", cui);
            }
        }).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
