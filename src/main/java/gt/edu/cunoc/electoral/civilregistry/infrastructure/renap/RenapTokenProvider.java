package gt.edu.cunoc.electoral.civilregistry.infrastructure.renap;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.RegistryUnavailableException;
import gt.edu.cunoc.electoral.configuration.RenapProperties;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.locks.ReentrantLock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

// Comparte un token por instancia y evita renovaciones simultáneas.
@Component
@Slf4j
class RenapTokenProvider {
    private final ReentrantLock lock = new ReentrantLock();
    private final RestClient client;
    private final RenapProperties properties;
    private final Clock clock;
    private String current;
    private Instant refreshAt;

    RenapTokenProvider(RenapProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        var http = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(properties.readTimeout());
        client = RestClient.builder().baseUrl(properties.baseUrl().toString()).requestFactory(factory).build();
    }

    RestClient client() {
        return client;
    }

    String token() {
        lock.lock();
        try {
            Instant now = clock.instant();
            if (current == null || !now.isBefore(refreshAt)) {
                Token response = requestToken();
                current = response.access_token();
                refreshAt = now.plusSeconds(response.expires_in() - 60);
            }
            return current;
        } finally {
            lock.unlock();
        }
    }

    void invalidate(String rejected) {
        lock.lock();
        try {
            // Un 401 tardío no debe descartar el token que otro hilo ya renovó.
            if (rejected.equals(current)) {
                current = null;
            }
        } finally {
            lock.unlock();
        }
    }

    private Token requestToken() {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "client_credentials");
        form.add("scope", properties.scope());
        Token token = client.post().uri("/oauth2/token")
                .headers(h -> h.setBasicAuth(properties.clientId(), properties.clientSecret()))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Token.class);
        if (token == null || token.access_token() == null || token.access_token().isBlank()
                || token.expires_in() <= 0) {
            log.warn("Respuesta OAuth de RENAP incompleta");
            throw new RegistryUnavailableException();
        }
        return token;
    }

    private record Token(String access_token, long expires_in) {
        @Override
        public String toString() {
            return "Token[protegido]";
        }
    }
}
