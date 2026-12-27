package gt.edu.cunoc.electoral.shared.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import gt.edu.cunoc.electoral.configuration.SecurityProperties;
import gt.edu.cunoc.electoral.shared.errors.Problems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtAudienceValidator;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import tools.jackson.databind.ObjectMapper;

// Rutas públicas aquí; el rol de cada operación se declara en su Endpoint con @PreAuthorize
// Dos emisores con claves distintas: esta API firma los tokens de las personas y enrollment-service, los suyos
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class SecurityConfig {
    private static final String AUTHORIZED_SERVICE = "enrollment-service";
    private static final String THIS_SERVICE = "electoral-api";
    private static final String SERVICE_ROLE = "SERVICE";
    private static final Set<String> USER_ROLES = Set.of("ADMIN", "REVIEWER", "CITIZEN");

    @Bean
    SecretKey signingKey(SecurityProperties properties) {
        return hmacKey(properties.jwtSecret());
    }

    @Bean
    NimbusJwtDecoder decoder(SecretKey key, SecurityProperties properties) {
        var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
        return decoder;
    }

    @Bean
    JwtEncoder encoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, ObjectMapper mapper, NimbusJwtDecoder userTokens,
            SecurityProperties properties) throws Exception {
        AuthenticationEntryPoint unauthorized = (req, res, ex) -> {
            res.setHeader("WWW-Authenticate", "Bearer");
            writeProblem(mapper, req, res, 401, "Se requiere un token válido.");
        };
        AccessDeniedHandler forbidden = (req, res, ex) ->
                writeProblem(mapper, req, res, 403, "No tiene permiso para esta operación.");
        Map<String, AuthenticationManager> issuers = Map.of(
                properties.issuer(), accepting(userTokens, USER_ROLES),
                AUTHORIZED_SERVICE, accepting(serviceTokens(properties), Set.of(SERVICE_ROLE)));
        // Público es para personas, con o sin sesión: un token de servicio solo sirve en /internal
        AuthorizationManager<RequestAuthorizationContext> anyoneButServices =
                AuthorizationManagers.not(AuthorityAuthorizationManager.hasRole(SERVICE_ROLE));
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(routes -> routes
                        .requestMatchers("/actuator/health/**", "/v3/api-docs/**",
                                "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/internal/**").hasRole(SERVICE_ROLE)
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/register")
                        .access(anyoneButServices)
                        .requestMatchers(HttpMethod.GET, "/api/v1/elections", "/api/v1/elections/*")
                        .access(anyoneButServices)
                        .requestMatchers(HttpMethod.GET, "/api/v1/elections/*/parties",
                                "/api/v1/elections/*/candidacies", "/api/v1/parties/*", "/api/v1/candidacies/*",
                                "/api/v1/parties/*/logo", "/api/v1/candidacies/*/photo",
                                "/api/v1/parties/*/legal-document", "/api/v1/candidacies/*/legal-document",
                                "/api/v1/elections/*/participation", "/api/v1/elections/*/results")
                        .access(anyoneButServices)
                        .anyRequest().hasAnyRole(USER_ROLES.toArray(String[]::new)))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden))
                .oauth2ResourceServer(server -> server.authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden)
                        .authenticationManagerResolver(new JwtIssuerAuthenticationManagerResolver(issuers::get)))
                .build();
    }

    private static NimbusJwtDecoder serviceTokens(SecurityProperties properties) {
        var decoder = NimbusJwtDecoder.withSecretKey(hmacKey(properties.serviceJwtSecret()))
                .macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(AUTHORIZED_SERVICE),
                new JwtClaimValidator<String>("sub", AUTHORIZED_SERVICE::equals),
                new JwtAudienceValidator(THIS_SERVICE),
                // Sin esto, un token sin vencimiento valdría para siempre
                new JwtClaimValidator<Instant>("exp", Objects::nonNull)));
        return decoder;
    }

    // Cada clave concede solo sus roles, diga lo que diga el token: quien tiene una no puede actuar con la otra
    private static AuthenticationManager accepting(NimbusJwtDecoder decoder, Set<String> grantableRoles) {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> Stream.ofNullable(jwt.getClaimAsString("role"))
                .filter(grantableRoles::contains)
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList());
        var provider = new JwtAuthenticationProvider(decoder);
        provider.setJwtAuthenticationConverter(converter);
        return provider::authenticate;
    }

    private static SecretKey hmacKey(String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    private void writeProblem(ObjectMapper mapper, HttpServletRequest request, HttpServletResponse response,
                              int status, String detail) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), Problems.create(status, detail, request.getRequestURI()));
    }
}
