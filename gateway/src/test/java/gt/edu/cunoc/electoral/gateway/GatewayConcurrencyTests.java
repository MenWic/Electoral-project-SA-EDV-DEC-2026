package gt.edu.cunoc.electoral.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

// Con la configuración real: un servicio lento se atiende con muchas peticiones a la vez, no de cinco en cinco
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class GatewayConcurrencyTests {
    private static final int CITIZENS = 20;
    private static final CountDownLatch ALL_WAITING = new CountDownLatch(CITIZENS);
    private static final HttpServer SERVICE = startService();

    @DynamicPropertySource
    static void instances(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.electoral-api[0].uri",
                () -> "http://127.0.0.1:" + SERVICE.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        SERVICE.stop(0);
    }

    @Test
    void servesManySlowRequestsAtOnce(@Value("${local.server.port}") int port) {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/elections")).build();
        var client = HttpClient.newHttpClient();

        var responses = IntStream.range(0, CITIZENS)
                .mapToObj(citizen -> client.sendAsync(request, HttpResponse.BodyHandlers.discarding()))
                .toList();

        assertThat(responses).allSatisfy(response -> assertThat(response.join().statusCode()).isEqualTo(200));
    }

    // Solo responde 200 cuando las veinte peticiones llegaron y esperan al mismo tiempo
    private static HttpServer startService() {
        try {
            var server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.createContext("/", exchange -> {
                try (exchange) {
                    ALL_WAITING.countDown();
                    exchange.sendResponseHeaders(ALL_WAITING.await(3, TimeUnit.SECONDS) ? 200 : 500, -1);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
