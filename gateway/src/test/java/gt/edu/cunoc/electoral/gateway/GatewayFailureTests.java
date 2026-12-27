package gt.edu.cunoc.electoral.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.apache.hc.client5.http.ConnectTimeoutException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.ResourceAccessException;

// Qué recibe el cliente cuando el servicio no responde: 503 o 504, nunca un 500
@ExtendWith(OutputCaptureExtension.class)
class GatewayFailureTests {
    private static final String INSTANCE = "spring.cloud.discovery.client.simple.instances.electoral-api[0].uri";

    // Un voto que agota la espera pudo aceptarse después: su ruta y su hora no quedan en el log
    @Test
    void aFailedVoteLeavesNoPathInTheLog(CapturedOutput output) {
        var failure = new ResourceAccessException(
                "I/O error on POST request for \"http://127.0.0.1/api/v1/elections/GT-2026/votes\": Read timed out",
                new SocketTimeoutException("Read timed out"));

        new GatewayErrorHandler().unreachable(failure, new MockHttpServletRequest());

        assertThat(output).contains("Read timed out").doesNotContain("/votes");
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
    @ActiveProfiles("test")
    class WithoutInstances {
        @Test
        void answers503(@Value("${local.server.port}") int port) throws Exception {
            assertProblem(port, 503);
        }
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
    @ActiveProfiles("test")
    class InstanceDown {
        @DynamicPropertySource
        static void instances(DynamicPropertyRegistry registry) {
            // Eureka todavía la lista, pero nadie escucha en ese puerto
            registry.add(INSTANCE, () -> "http://127.0.0.1:9");
        }

        @Test
        void answers503(@Value("${local.server.port}") int port) throws Exception {
            assertProblem(port, 503);
        }
    }

    // Un contenedor detenido no rechaza la conexión: la deja esperando
    @Test
    void aConnectionTimeoutIs503BecauseNothingWasSent() {
        var failure = new ResourceAccessException("sin conexión", new ConnectTimeoutException("2 s"));

        var problem = new GatewayErrorHandler().unreachable(failure, new MockHttpServletRequest());

        assertThat(problem.getStatus()).isEqualTo(503);
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
            properties = "spring.http.clients.read-timeout=300ms")
    @ActiveProfiles("test")
    class InstanceTooSlow {
        // Acepta la conexión y nunca responde
        private static final ServerSocket SILENT = openSilentServer();

        @DynamicPropertySource
        static void instances(DynamicPropertyRegistry registry) {
            registry.add(INSTANCE, () -> "http://127.0.0.1:" + SILENT.getLocalPort());
        }

        @Test
        void answers504(@Value("${local.server.port}") int port) throws Exception {
            assertProblem(port, 504);
        }
    }

    // El servicio responde, pero todas sus conexiones están ocupadas: esta petición nunca salió
    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
            "electoral.connections.max-per-service=1", "electoral.connections.wait-limit=200ms",
            "spring.http.clients.read-timeout=2s"})
    @ActiveProfiles("test")
    class ConnectionsExhausted {
        private static final ServerSocket SILENT = openSilentServer();

        @DynamicPropertySource
        static void instances(DynamicPropertyRegistry registry) {
            registry.add(INSTANCE, () -> "http://127.0.0.1:" + SILENT.getLocalPort());
        }

        @Test
        void answers503WithoutWaitingForTheSlowOne(@Value("${local.server.port}") int port) throws Exception {
            var uri = URI.create("http://127.0.0.1:" + port + "/api/v1/elections");
            var slow = HttpClient.newHttpClient().sendAsync(HttpRequest.newBuilder(uri).build(),
                    HttpResponse.BodyHandlers.ofString());
            SILENT.accept();

            assertProblem(port, 503);

            assertThat(slow).isNotDone();
        }
    }

    private static void assertProblem(int port, int status) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/elections")).build();

        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        // La respuesta no revela direcciones ni nombres internos
        assertThat(response.body()).contains("\"traceId\":\"").doesNotContain("127.0.0.1", "electoral-api");
    }

    private static ServerSocket openSilentServer() {
        try {
            return new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
