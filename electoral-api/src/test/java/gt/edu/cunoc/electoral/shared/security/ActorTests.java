package gt.edu.cunoc.electoral.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class ActorTests {

    @Test
    void readsAccountRoleAndCuiFromTheToken() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "HS256").subject("7")
                .claim("role", "CITIZEN").claim("cui", "1234567890101")
                .issuedAt(Instant.parse("2026-12-20T00:00:00Z")).build();

        Actor actor = Actor.from(new JwtAuthenticationToken(jwt));

        assertThat(actor).isEqualTo(new Actor(7L, "CITIZEN", "1234567890101"));
        assertThat(actor.isAdmin()).isFalse();
    }

    @Test
    void rejectsAuthenticationWithoutJwt() {
        assertThatThrownBy(() -> Actor.from(new TestingAuthenticationToken("user", "pass")))
                .isInstanceOf(IllegalStateException.class);
    }
}
