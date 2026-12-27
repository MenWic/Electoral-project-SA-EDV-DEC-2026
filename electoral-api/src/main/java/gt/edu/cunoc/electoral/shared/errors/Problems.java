package gt.edu.cunoc.electoral.shared.errors;

import java.net.URI;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;

// Forma común de los errores: título y tipo según el código HTTP, y el traceId para buscar la petición en los logs
public final class Problems {
    private Problems() {}

    public static ProblemDetail create(int status, String detail, String path) {
        ProblemDetail problem = ProblemDetail.forStatus(status);
        String title = switch (status) {
            case 400 -> "Solicitud inválida";
            case 401 -> "Autenticación requerida";
            case 403 -> "Acceso denegado";
            case 404 -> "Recurso no encontrado";
            case 405 -> "Método no permitido";
            case 409 -> "Conflicto";
            case 413 -> "Archivo demasiado grande";
            case 415 -> "Formato no admitido";
            case 422 -> "Regla de negocio incumplida";
            case 500 -> "Error interno";
            case 503 -> "Servicio no disponible";
            default -> "Error de solicitud";
        };
        String slug = switch (status) {
            case 400 -> "invalid-input";
            case 401 -> "unauthorized";
            case 403 -> "forbidden";
            case 404 -> "not-found";
            case 409 -> "conflict";
            case 413 -> "payload-too-large";
            case 422 -> "business-rule";
            case 500 -> "internal-error";
            case 503 -> "external-service";
            default -> "http-" + status;
        };
        problem.setType(URI.create("https://electoral.example/problems/" + slug));
        problem.setTitle(title);
        problem.setDetail(detail == null ? title : detail);
        problem.setInstance(URI.create(path));
        problem.setProperty("traceId", MDC.get("traceId"));
        return problem;
    }
}
