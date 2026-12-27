package gt.edu.cunoc.electoral.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

// Cuatro servidores HTTP mínimos ocupan el lugar de los servicios y anotan lo que reciben
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class GatewayRoutingTests {
    private record Received(int port, String path, String authorization, List<String> traceIds, int bodySize) {}

    private static final String UNAVAILABLE = "/api/v1/elections/OCUPADA/enrollments";
    private static final String SERVICE_ERROR = "{\"title\":\"error del servicio\"}";
    private static final List<Received> RECEIVED = new CopyOnWriteArrayList<>();
    private static final HttpServer SERVICE = startService();
    private static final HttpServer NOTIFICATIONS = startService();
    private static final HttpServer ENROLLMENT = startService();
    private static final HttpServer VOTING = startService();

    @Value("${local.server.port}")
    private int port;

    @DynamicPropertySource
    static void instances(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.electoral-api[0].uri",
                () -> "http://127.0.0.1:" + SERVICE.getAddress().getPort());
        registry.add("spring.cloud.discovery.client.simple.instances.notifications-service[0].uri",
                () -> "http://127.0.0.1:" + NOTIFICATIONS.getAddress().getPort());
        registry.add("spring.cloud.discovery.client.simple.instances.enrollment-service[0].uri",
                () -> "http://127.0.0.1:" + ENROLLMENT.getAddress().getPort());
        registry.add("spring.cloud.discovery.client.simple.instances.voting-service[0].uri",
                () -> "http://127.0.0.1:" + VOTING.getAddress().getPort());
    }

    @BeforeEach
    void clear() {
        RECEIVED.clear();
    }

    @AfterAll
    static void stop() {
        SERVICE.stop(0);
        NOTIFICATIONS.stop(0);
        ENROLLMENT.stop(0);
        VOTING.stop(0);
    }

    @Test
    void routesByLogicalNameAndKeepsTheServiceResponse() throws Exception {
        var token = TestTokens.valid();

        var response = send(request("/api/v1/notifications?page=0").header("Authorization", token));

        assertThat(RECEIVED).singleElement().satisfies(received -> {
            assertThat(received.path()).isEqualTo("/api/v1/notifications?page=0");
            assertThat(received.authorization()).isEqualTo(token);
        });
        assertThat(response.statusCode()).isEqualTo(500);
        assertThat(response.body()).isEqualTo(SERVICE_ERROR);
    }

    @Test
    void eachRouteReachesTheServiceThatOwnsIt() throws Exception {
        send(request("/api/v1/notifications").header("Authorization", TestTokens.valid()));
        for (var path : List.of("/enrollments", "/enrollments/me", "/enrollment-requests", "/enrollment-requests/me")) {
            send(request("/api/v1/elections/GT-2026" + path).header("Authorization", TestTokens.valid()));
        }
        for (var path : List.of("/ballot", "/votes", "/participation", "/results", "/results/publications")) {
            send(request("/api/v1/elections/GT-2026" + path).header("Authorization", TestTokens.valid()));
        }
        send(request("/api/v1/elections"));
        send(request("/api/v1/elections/GT-2026/table-occupancy").header("Authorization", TestTokens.valid()));

        int enrollment = ENROLLMENT.getAddress().getPort();
        int voting = VOTING.getAddress().getPort();
        int electoralApi = SERVICE.getAddress().getPort();
        assertThat(RECEIVED).extracting(Received::port).containsExactly(NOTIFICATIONS.getAddress().getPort(),
                enrollment, enrollment, enrollment, enrollment, voting, voting, voting, voting, voting, electoralApi,
                electoralApi);
    }

    @Test
    void createsTheTraceIdAndDiscardsTheOneFromTheClient() throws Exception {
        var response = send(request("/api/v1/elections").header("X-Trace-Id", "elegido-por-el-cliente"));

        var traceId = response.headers().allValues("X-Trace-Id");
        assertThat(traceId).hasSize(1).doesNotContain("elegido-por-el-cliente", "del-servicio");
        assertThat(RECEIVED).singleElement()
                .satisfies(received -> assertThat(received.traceIds()).isEqualTo(traceId));
    }

    @Test
    void anInvalidTokenNeverReachesTheService() throws Exception {
        for (var invalid : List.of("Bearer no-es-un-token", TestTokens.expired(), TestTokens.fromAnotherIssuer(),
                TestTokens.signedWithAnotherKey())) {
            var response = send(request("/api/v1/notifications").header("Authorization", invalid));

            assertThat(response.statusCode()).isEqualTo(401);
            assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
            assertThat(response.body()).contains("Se requiere un token válido.", "\"traceId\":\"");
        }
        assertThat(RECEIVED).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/elections/GT-2026/enrollments",
            "/api/v1/elections/GT-2026/enrollment-requests/me", "/api/v1/parties/1/legal-document",
            "/api/v1/candidacies/1/legal-document", "/api/v1/notifications", "/api/v1/elections/GT-2026/ballot",
            "/api/v1/elections/GT-2026/votes", "/api/v1/elections/GT-2026/results/publications"})
    void protectedRoutesNeedAToken(String path) throws Exception {
        assertThat(send(request(path)).statusCode()).isEqualTo(401);
        assertThat(RECEIVED).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/elections", "/api/v1/elections/GT-2026", "/api/v1/elections/GT-2026/parties",
            "/api/v1/elections/GT-2026/candidacies", "/api/v1/parties/1", "/api/v1/parties/1/logo",
            "/api/v1/candidacies/1", "/api/v1/candidacies/1/photo", "/api/v1/elections/GT-2026/participation",
            "/api/v1/elections/GT-2026/results"})
    void publicQueriesDoNotNeedAToken(String path) throws Exception {
        send(request(path));

        assertThat(RECEIVED).extracting(Received::path).containsExactly(path);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/internal/v1/seat-reservations/1", "/v3/api-docs", "/swagger-ui.html", "/actuator/env"})
    void doesNotPublishAnythingOutsideTheApi(String path) throws Exception {
        var response = send(request(path).header("Authorization", TestTokens.valid()));

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(RECEIVED).isEmpty();
    }

    // Más que el límite por defecto de Spring (1 MB): el tamaño permitido lo decide el servicio
    @Test
    void filesPassThroughUntouched() throws Exception {
        var file = new byte[3_000_000];

        send(request("/api/v1/elections/GT-2026/parties").header("Authorization", TestTokens.valid())
                .header("Content-Type", "multipart/form-data; boundary=limite")
                .POST(HttpRequest.BodyPublishers.ofByteArray(file)));

        assertThat(RECEIVED).singleElement()
                .satisfies(received -> assertThat(received.bodySize()).isEqualTo(file.length));
    }

    // El Gateway no sabe si la operación es idempotente: repetirla podría duplicar un trámite
    @ParameterizedTest
    @ValueSource(strings = {"GET", "POST"})
    void aRequestAnsweredWith503IsNotRepeated(String method) throws Exception {
        var response = send(request(UNAVAILABLE).header("Authorization", TestTokens.valid())
                .method(method, HttpRequest.BodyPublishers.noBody()));

        assertThat(response.statusCode()).isEqualTo(503);
        assertThat(RECEIVED).hasSize(1);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
    }

    private static HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpServer startService() {
        try {
            var server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/", GatewayRoutingTests::respond);
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void respond(HttpExchange exchange) throws IOException {
        var headers = exchange.getRequestHeaders();
        RECEIVED.add(new Received(exchange.getLocalAddress().getPort(), exchange.getRequestURI().toString(),
                headers.getFirst("Authorization"), headers.get("X-Trace-Id"),
                exchange.getRequestBody().readAllBytes().length));
        var body = SERVICE_ERROR.getBytes();
        exchange.getResponseHeaders().add("Content-Type", "application/problem+json");
        exchange.getResponseHeaders().add("X-Trace-Id", "del-servicio");
        exchange.sendResponseHeaders(exchange.getRequestURI().getPath().equals(UNAVAILABLE) ? 503 : 500, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }
}
