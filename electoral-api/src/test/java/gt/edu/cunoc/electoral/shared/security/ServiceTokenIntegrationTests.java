package gt.edu.cunoc.electoral.shared.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.configuration.SecurityProperties;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

// Tokens firmados de verdad: cada clave abre solo sus rutas, sin importar qué rol diga el token
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ServiceTokenIntegrationTests {
    private static final String INTERNAL = "/internal/v1/seat-reservations/0f8fad5b-d9cb-469f-a165-70867728950e";
    private static final String USER_ROUTE = "/api/v1/elections/GT-2027/table-occupancy";
    private static final String PUBLIC_ROUTE = "/api/v1/elections";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SecurityProperties properties;

    @Autowired
    private JwtTokenIssuer userTokens;

    @Test
    void acceptsTheAuthorizedService() throws Exception {
        mvc.perform(with(serviceToken(claims -> { }), delete(INTERNAL))).andExpect(status().isNoContent());
    }

    @Test
    void rejectsInternalRoutesWithoutToken() throws Exception {
        mvc.perform(delete(INTERNAL)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void rejectsUsersOnInternalRoutes() throws Exception {
        mvc.perform(with(userTokens.issue("1", "ADMIN", null), delete(INTERNAL))).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void rejectsTheServiceOnUserRoutesEvenOnPublicOnes() throws Exception {
        String token = serviceToken(claims -> { });

        mvc.perform(with(token, get(USER_ROUTE))).andExpect(status().isForbidden());
        mvc.perform(with(token, get(PUBLIC_ROUTE))).andExpect(status().isForbidden());
    }

    @Test
    void theUserKeyCannotGrantTheServiceRole() throws Exception {
        mvc.perform(with(userTokens.issue("1", "SERVICE", null), delete(INTERNAL))).andExpect(status().isForbidden());
    }

    @Test
    void theServiceKeyCannotGrantAUserRole() throws Exception {
        String token = serviceToken(claims -> claims.claim("role", "ADMIN"));

        mvc.perform(with(token, get(USER_ROUTE))).andExpect(status().isForbidden());
    }

    @Test
    void rejectsTokensForAnotherAudienceSubjectOrWithoutAValidExpiration() throws Exception {
        List<Consumer<JwtClaimsSet.Builder>> mistakes = List.of(
                claims -> claims.audience(List.of("voting-service")),
                claims -> claims.subject("voting-service"),
                claims -> claims.issuer("voting-service"),
                claims -> claims.claims(all -> all.remove("exp")),
                claims -> claims.issuedAt(Instant.now().minusSeconds(600)).expiresAt(Instant.now().minusSeconds(300)));

        for (var mistake : mistakes) {
            mvc.perform(with(serviceToken(mistake), delete(INTERNAL))).andExpect(status().isUnauthorized());
        }
    }

    private String serviceToken(Consumer<JwtClaimsSet.Builder> change) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer("enrollment-service").subject("enrollment-service")
                .audience(List.of("electoral-api")).claim("role", "SERVICE").issuedAt(now)
                .expiresAt(now.plusSeconds(60));
        change.accept(claims);
        var key = new ImmutableSecret<>(properties.serviceJwtSecret().getBytes(StandardCharsets.UTF_8));
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new NimbusJwtEncoder(key).encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }

    private static MockHttpServletRequestBuilder with(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }
}
