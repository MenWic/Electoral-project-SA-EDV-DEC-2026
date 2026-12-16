package gt.edu.cunoc.electoral;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import org.springframework.beans.factory.annotation.Value;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class SecurityProblemDetailsTests {
    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ObjectMapper mapper;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void missingTokenReturnsCorrelatedProblem() throws Exception {
        var response = withoutToken("trace-42");
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("Content-Type").orElseThrow())
                .startsWith("application/problem+json");
        var problem = mapper.readTree(response.body());
        assertThat(problem.path("traceId").asString()).isEqualTo("trace-42");
        assertThat(problem.path("instance").asString()).isEqualTo("/api/v1/protected");
        assertThat(problem.path("status").asInt()).isEqualTo(401);
    }

    @Test
    void replacesInvalidTraceId() throws Exception {
        var response = withoutToken("bad.id");
        var id = response.headers().firstValue("X-Trace-Id").orElseThrow();
        assertThat(id).matches("[a-f0-9]{32}");
        assertThat(mapper.readTree(response.body()).path("traceId").asString()).isEqualTo(id);
    }

    private HttpResponse<String> withoutToken(String id) throws Exception {
        var uri = URI.create("http://localhost:" + port + "/api/v1/protected");
        var request = HttpRequest.newBuilder(uri).header("X-Trace-Id", id).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
