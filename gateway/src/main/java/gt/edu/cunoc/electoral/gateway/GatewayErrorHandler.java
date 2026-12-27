package gt.edu.cunoc.electoral.gateway;

import jakarta.servlet.http.HttpServletRequest;
import java.net.SocketTimeoutException;
import java.net.URI;
import org.apache.hc.client5.http.ConnectTimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

// Solo los fallos del propio Gateway, en el mismo formato que los servicios. La respuesta de error de un servicio
// pasa sin cambios
@RestControllerAdvice
class GatewayErrorHandler {
    private static final Logger log = LoggerFactory.getLogger(GatewayErrorHandler.class);

    @ExceptionHandler
    ResponseEntity<ProblemDetail> unauthenticated(AuthenticationException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problem(HttpStatus.UNAUTHORIZED, "unauthorized", "Autenticación requerida",
                        "Se requiere un token válido.", request));
    }

    @ExceptionHandler
    ProblemDetail withoutRoute(NoResourceFoundException ex, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "not-found", "Recurso no encontrado", "La ruta no existe.", request);
    }

    // Eureka no tiene ninguna instancia con ese nombre
    @ExceptionHandler
    ProblemDetail withoutInstances(HttpServerErrorException ex, HttpServletRequest request) {
        log.warn("Sin instancias disponibles: {}", ex.getMessage());
        return unavailable(request);
    }

    // La instancia está registrada, pero no aceptó la conexión o no respondió a tiempo
    @ExceptionHandler
    ProblemDetail unreachable(ResourceAccessException ex, HttpServletRequest request) {
        // El mensaje de la excepción trae la ruta, y un voto que agotó la espera pudo aceptarse después
        log.warn("La instancia no respondió: {}", ex.getMostSpecificCause().getMessage());
        if (sentWithoutAnswer(ex.getCause())) {
            return problem(HttpStatus.GATEWAY_TIMEOUT, "gateway-timeout", "Tiempo de espera agotado",
                    "El servicio no respondió a tiempo.", request);
        }
        return unavailable(request);
    }

    // Agotar el tiempo al conectar no cuenta: la petición nunca llegó al servicio y la respuesta es 503
    private static boolean sentWithoutAnswer(Throwable cause) {
        return cause instanceof SocketTimeoutException && !(cause instanceof ConnectTimeoutException);
    }

    private static ProblemDetail unavailable(HttpServletRequest request) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "external-service", "Servicio no disponible",
                "El servicio no está disponible, intente más tarde.", request);
    }

    private static ProblemDetail problem(HttpStatus status, String slug, String title, String detail,
                                         HttpServletRequest request) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("https://electoral.example/problems/" + slug));
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("traceId", MDC.get(RequestTracingFilter.MDC_KEY));
        return problem;
    }
}
