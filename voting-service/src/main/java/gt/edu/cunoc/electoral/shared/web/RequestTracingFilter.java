package gt.edu.cunoc.electoral.shared.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Registra cada petición con el traceId que asignó el Gateway, para seguirla entre servicios
// Un valor con otro formato se reemplaza: iría tal cual al log y permitiría falsificar líneas
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
class RequestTracingFilter extends OncePerRequestFilter {
    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9-]{1,64}");
    private static final String HEADER = "X-Trace-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        long start = System.nanoTime();
        String incoming = request.getHeader(HEADER);
        String id = incoming != null && VALID.matcher(incoming).matches()
                ? incoming : UUID.randomUUID().toString().replace("-", "");
        MDC.put("traceId", id);
        try {
            response.setHeader(HEADER, id);
            chain.doFilter(request, response);
        } finally {
            try {
                if (!isVote(request)) {
                    log.info("{} {} {} {} ms", request.getMethod(), request.getRequestURI(),
                            response.getStatus(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
                }
            } finally {
                MDC.remove("traceId");
            }
        }
    }

    // La hora de un voto aceptado no se registra: acercaría a la persona con su papeleta
    private static boolean isVote(HttpServletRequest request) {
        return request.getRequestURI().endsWith("/votes");
    }
}
