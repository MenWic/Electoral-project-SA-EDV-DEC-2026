package gt.edu.cunoc.electoral;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

// electoral-api sustituido por un servidor HTTP local: se llama por la red, con el cliente y los tiempos reales
// Cumple el contrato del cupo (repetir no cambia nada y liberar impide reservar después) y falla cuando se le pide
@TestConfiguration(proxyBeanMethods = false)
public class ElectoralApiStub {
    public enum Failure {
        NONE, UNAVAILABLE, BROKEN, CLOSED_PHASE, SLOW_AFTER_RESERVING, CUT_AFTER_RESERVING
    }

    public record Call(String method, String path, String authorization, String traceId) {
    }

    private static final int SLOW_MILLIS = 1_800;
    private static final HttpServer SERVER = start();
    private static final List<Call> CALLS = new CopyOnWriteArrayList<>();
    private static final Set<String> RESERVED = ConcurrentHashMap.newKeySet();
    private static final Set<String> RELEASED = ConcurrentHashMap.newKeySet();
    private static volatile int capacity;
    private static volatile Failure onReserve;
    private static volatile Failure onRelease;
    private static volatile String stuckSaga;
    private static volatile Failure onOccupancy;

    // Eureka no participa en las pruebas: LoadBalancer toma la instancia de esta lista
    @Bean
    DynamicPropertyRegistrar electoralApiInstance() {
        return properties -> properties.add("spring.cloud.discovery.client.simple.instances.electoral-api[0].uri",
                () -> "http://127.0.0.1:" + SERVER.getAddress().getPort());
    }

    public static void reset(int seats) {
        CALLS.clear();
        RESERVED.clear();
        RELEASED.clear();
        capacity = seats;
        failOnReserve(Failure.NONE);
        failOnRelease(Failure.NONE);
        stuckSaga = null;
        failOnOccupancy(Failure.NONE);
    }

    public static void failOnReserve(Failure failure) {
        onReserve = failure;
    }

    public static void failOnRelease(Failure failure) {
        onRelease = failure;
    }

    public static void failOnReleaseOf(UUID sagaId) {
        stuckSaga = sagaId.toString();
    }

    public static void failOnOccupancy(Failure failure) {
        onOccupancy = failure;
    }

    public static void givenReservedSeat(String sagaId) {
        RESERVED.add(sagaId);
    }

    public static int occupied() {
        return RESERVED.size();
    }

    public static List<Call> calls(String method) {
        return CALLS.stream().filter(call -> call.method().equals(method)).toList();
    }

    private static HttpServer start() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.createContext("/internal/v1/seat-reservations/", ElectoralApiStub::seat);
            server.createContext("/internal/v1/elections/", ElectoralApiStub::occupancy);
            server.start();
            return server;
        } catch (IOException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static void seat(HttpExchange exchange) throws IOException {
        record(exchange);
        String path = exchange.getRequestURI().getPath();
        String sagaId = path.substring(path.lastIndexOf('/') + 1);
        if (exchange.getRequestMethod().equals("DELETE")) {
            release(exchange, sagaId);
        } else {
            reserve(exchange, sagaId);
        }
    }

    private static void reserve(HttpExchange exchange, String sagaId) throws IOException {
        switch (onReserve) {
            case UNAVAILABLE -> respond(exchange, 503, "{}");
            case BROKEN -> respond(exchange, 500, "{}");
            case CLOSED_PHASE -> respond(exchange, 409, "{}");
            case SLOW_AFTER_RESERVING -> {
                take(sagaId);
                pause();
                respond(exchange, 200, seatJson());
            }
            case CUT_AFTER_RESERVING -> {
                take(sagaId);
                exchange.close();
            }
            case NONE -> {
                boolean taken = take(sagaId);
                respond(exchange, taken ? 200 : 422, taken ? seatJson() : "{}");
            }
        }
    }

    private static void release(HttpExchange exchange, String sagaId) throws IOException {
        if (onRelease != Failure.NONE) {
            respond(exchange, 503, "{}");
            return;
        }
        if (sagaId.equals(stuckSaga)) {
            respond(exchange, 500, "{}");
            return;
        }
        synchronized (RESERVED) {
            RESERVED.remove(sagaId);
            RELEASED.add(sagaId);
        }
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }

    private static void occupancy(HttpExchange exchange) throws IOException {
        record(exchange);
        if (onOccupancy != Failure.NONE) {
            respond(exchange, 503, "{}");
            return;
        }
        respond(exchange, 200, "{\"capacity\":%d,\"occupied\":%d,\"available\":%d}"
                .formatted(capacity, occupied(), capacity - occupied()));
    }

    private static boolean take(String sagaId) {
        synchronized (RESERVED) {
            if (RESERVED.contains(sagaId)) {
                return true;
            }
            return !RELEASED.contains(sagaId) && RESERVED.size() < capacity && RESERVED.add(sagaId);
        }
    }

    private static String seatJson() {
        return """
                {"tableId":4,"tableCode":"M-1","centerCode":"C-1","centerName":"Escuela Central",
                "centerAddress":"6a avenida, zona 1","departmentCode":"01","municipalityCode":"0101"}
                """;
    }

    private static void record(HttpExchange exchange) throws IOException {
        exchange.getRequestBody().readAllBytes();
        var headers = exchange.getRequestHeaders();
        CALLS.add(new Call(exchange.getRequestMethod(), exchange.getRequestURI().toString(),
                headers.getFirst("Authorization"), headers.getFirst("X-Trace-Id")));
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        try (exchange) {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    private static void pause() {
        try {
            Thread.sleep(SLOW_MILLIS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
