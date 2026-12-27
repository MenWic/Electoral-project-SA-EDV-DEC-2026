package gt.edu.cunoc.electoral.shared.errors;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// Traduce cada error a una respuesta Problem Details (RFC 9457). El 401 y el 403 previos al Endpoint: SecurityConfig
// Lo inesperado se registra completo en el log y el cliente solo recibe un mensaje genérico con su traceId
@RestControllerAdvice
@Slf4j
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private record Violation(String field, String message) {}

    @ExceptionHandler
    ProblemDetail application(ApplicationException ex, HttpServletRequest request) {
        int status = switch (ex) {
            case InvalidInputException ignored -> 400;
            case UnauthenticatedException ignored -> 401;
            case NotFoundException ignored -> 404;
            case ForbiddenException ignored -> 403;
            case ConflictException ignored -> 409;
            case PayloadTooLargeException ignored -> 413;
            case BusinessRuleException ignored -> 422;
            case ExternalServiceException ignored -> 503;
            default -> 500;
        };
        if (status == 500) {
            return unexpected(ex, request);
        }
        return Problems.create(status, ex.getMessage(), request.getRequestURI());
    }

    // Respaldo: cada adaptador traduce sus restricciones con nombre; si llega aquí falta traducir una
    @ExceptionHandler
    ProblemDetail conflict(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Restricción sin traducir: {}", ex.getMostSpecificCause().getMessage());
        return Problems.create(409, "Los datos entran en conflicto con el estado actual.", request.getRequestURI());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail denied(HttpServletRequest request) {
        return Problems.create(403, "No tiene permiso para esta operación.", request.getRequestURI());
    }

    @ExceptionHandler
    ProblemDetail validation(ConstraintViolationException ex, HttpServletRequest request) {
        var problem = Problems.create(400, "Revise los campos enviados.", request.getRequestURI());
        problem.setProperty("errors", ex.getConstraintViolations().stream()
                .map(v -> new Violation(v.getPropertyPath().toString(), v.getMessage())).toList());
        return problem;
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var servlet = ((ServletWebRequest) request).getRequest();
        String detail = switch (ex) {
            case MaxUploadSizeExceededException ignored -> "La carga supera el tamaño permitido.";
            case HttpMessageNotReadableException ignored ->
                    "El cuerpo no es JSON válido o un valor tiene formato incorrecto.";
            case TypeMismatchException ignored -> "Un parámetro tiene un valor no válido.";
            default -> null;
        };
        var problem = Problems.create(status.value(), detail, servlet.getRequestURI());
        if (status.value() == 400) {
            problem.setProperty("errors", violations(ex));
        }
        if (status.value() == 500) {
            problem = unexpected(ex, servlet);
        }
        return super.handleExceptionInternal(ex, problem, headers, status, request);
    }

    private List<Violation> violations(Exception ex) {
        if (ex instanceof MethodArgumentNotValidException invalid) {
            return invalid.getBindingResult().getAllErrors().stream()
                    .map(e -> new Violation(e instanceof FieldError f ? f.getField() : e.getObjectName(),
                            e.getDefaultMessage())).toList();
        }
        if (ex instanceof HandlerMethodValidationException invalid) {
            return invalid.getParameterValidationResults().stream().flatMap(result ->
                    result.getResolvableErrors().stream().map(e -> new Violation(
                            result.getMethodParameter().getParameterName(), e.getDefaultMessage()))).toList();
        }
        return List.of();
    }

    @ExceptionHandler
    ProblemDetail unexpected(Exception ex, HttpServletRequest request) {
        log.error("Fallo inesperado en {}", request.getRequestURI(), ex);
        return Problems.create(500, "No se pudo procesar la solicitud.", request.getRequestURI());
    }
}
