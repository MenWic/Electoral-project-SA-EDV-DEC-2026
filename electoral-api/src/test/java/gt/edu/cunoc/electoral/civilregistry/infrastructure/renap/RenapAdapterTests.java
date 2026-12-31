package gt.edu.cunoc.electoral.civilregistry.infrastructure.renap;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.RegistryUnavailableException;
import gt.edu.cunoc.electoral.configuration.RenapProperties;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba la traducción del protocolo con un servidor HTTP local sin Spring
class RenapAdapterTests {
    private static final String CUI = "1234567890101";
    private final AtomicInteger tokens = new AtomicInteger();
    private final AtomicInteger calls = new AtomicInteger();
    private final TestClock clock = new TestClock();
    private HttpServer server;
    private RenapCitizenRegistry registry;
    private RenapTerritoryCatalog catalog;
    private volatile int status = 200;
    private volatile boolean slow;
    private volatile boolean empty;
    private volatile boolean rejectFirst;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/oauth2/token", this::token);
        server.createContext("/api/v1/", this::resource);
        server.start();
        var uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api");
        var properties = new RenapProperties(uri, "test", "test", "territories:read citizens:read",
                Duration.ofSeconds(2), Duration.ofMillis(300), Duration.ofMillis(100), Duration.ofDays(1),
                Duration.ofMinutes(1));
        var client = new RenapClient(new RenapTokenProvider(properties, clock));
        registry = new RenapCitizenRegistry(client);
        catalog = new RenapTerritoryCatalog(client, properties, clock);
    }

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sharesTokenUntilRenewalWindow() {
        assertTrue(registry.findByCui(CUI).orElseThrow().enabled());
        clock.seconds = 839;
        empty = true;
        assertTrue(registry.findByCui(CUI).isEmpty());
        assertEquals(1, tokens.get());
        clock.seconds = 840;
        registry.findByCui(CUI);
        assertEquals(2, tokens.get());
    }

    @Test
    void concurrentRequestsShareOneToken() throws Exception {
        try (var pool = Executors.newFixedThreadPool(3)) {
            var first = pool.submit(() -> registry.findByCui(CUI));
            var second = pool.submit(() -> registry.findByCui(CUI));
            assertEquals(CUI, first.get().orElseThrow().cui());
            assertTrue(second.get().isPresent());
            assertEquals(1, tokens.get());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {503, 500, 429, 403})
    void translatesWithoutRetry(int code) {
        status = code;
        assertThrows(RegistryUnavailableException.class, () -> registry.findByCui(CUI));
        assertEquals(1, calls.get());
    }

    @Test
    void retriesWithFreshToken() {
        rejectFirst = true;
        assertTrue(registry.findByCui(CUI).isPresent());
        assertEquals(2, tokens.get());
        assertEquals(2, calls.get());
    }

    @Test
    void stopsAfterSecondUnauthorized() {
        status = 401;
        assertThrows(RegistryUnavailableException.class, () -> registry.findByCui(CUI));
        assertEquals(2, calls.get());
    }

    @Test
    void timesOutBeforeTheSlowResponse() {
        registry.findByCui(CUI);
        slow = true;
        long start = System.nanoTime();
        assertThrows(RegistryUnavailableException.class, () -> registry.findByCui(CUI));
        assertTrue(Duration.ofNanos(System.nanoTime() - start).toMillis() < 1400);
    }

    @Test
    void keepsExpiredCatalogWhenProviderFails() {
        assertEquals("01", catalog.departments().getFirst().code());
        assertEquals("0101", catalog.municipalitiesOf("01").getFirst().code());
        assertTrue(catalog.findMunicipality("0101").isPresent());
        assertEquals(2, calls.get());
        clock.seconds = 86400;
        status = 503;
        assertEquals("01", catalog.departments().getFirst().code());
        assertEquals(3, calls.get());
        // No insiste en cada solicitud: vuelve a preguntar pasada la espera
        catalog.departments();
        assertEquals(3, calls.get());
        clock.seconds += 60;
        catalog.departments();
        assertEquals(4, calls.get());
    }

    @Test
    void failsWithoutSnapshot() {
        status = 503;
        assertThrows(RegistryUnavailableException.class, catalog::departments);
    }

    private void token(HttpExchange exchange) throws IOException {
        String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (!exchange.getRequestMethod().equals("POST")
                || !"Basic dGVzdDp0ZXN0".equals(exchange.getRequestHeaders().getFirst("Authorization"))
                || !form.contains("grant_type=client_credentials")
                || !form.contains("scope=territories%3Aread+citizens%3Aread")) {
            respond(exchange, 400, "{}");
            return;
        }
        respond(exchange, 200, """
                {"access_token":"sample%d","expires_in":900,"token_type":"Bearer"}
                """.formatted(tokens.incrementAndGet()));
    }

    private void resource(HttpExchange exchange) throws IOException {
        int call = calls.incrementAndGet();
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (slow) {
            try {
                Thread.sleep(1600);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        }
        if (rejectFirst && call == 1 || !("Bearer sample" + tokens.get())
                .equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
            respond(exchange, 401, "{}");
            return;
        }
        String response = switch (exchange.getRequestURI().toString()) {
            case "/api/v1/departments" -> """
                    [{"code":"01","name":"Guatemala"}]
                    """;
            case "/api/v1/municipalities" -> """
                    [{"code":"0101","name":"Guatemala","departmentCode":"01"}]
                    """;
            case "/api/v1/citizens" -> !exchange.getRequestMethod().equals("QUERY") || !body.contains(CUI)
                    ? "{}" : empty ? """
                    {"content":[]}
                    """ : """
                    {"content":[{"cui":"%s","firstNames":"Ana","lastNames":"Prueba","birthDate":"1990-01-02",
                    "departmentCode":"01","municipalityCode":"0101","enabled":true}]}
                    """.formatted(CUI);
            default -> "{}";
        };
        respond(exchange, status, response);
    }

    private void respond(HttpExchange exchange, int code, String body) throws IOException {
        try (exchange) {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(code, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    // Permite vencer el token y los catálogos sin esperas reales
    private static final class TestClock extends Clock {
        private long seconds;

        @Override
        public Instant instant() {
            return Instant.ofEpochSecond(seconds);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant(), zone);
        }
    }
}
