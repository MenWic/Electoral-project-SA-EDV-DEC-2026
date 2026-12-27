package gt.edu.cunoc.electoral.civilregistry.infrastructure.renap;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.RegistryUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

// Centraliza los errores de RENAP y repite solo una consulta rechazada por token
@Component
@Slf4j
class RenapClient {
    private final RenapTokenProvider tokens;

    RenapClient(RenapTokenProvider tokens) {
        this.tokens = tokens;
    }

    // NEVER: con una transacción abierta, un RENAP lento retendría conexiones de la base
    @Transactional(propagation = Propagation.NEVER)
    public <T> T request(String path, Object body, Class<T> type) {
        try {
            return send(path, body, type, true);
        } catch (RestClientResponseException failure) {
            int code = failure.getStatusCode().value();
            log.warn("RENAP respondió {}{}", code, code == 403 ? ". Revisar el scope configurado" : "");
            throw new RegistryUnavailableException();
        } catch (RestClientException failure) {
            log.warn("Error de comunicación con RENAP: {}", failure.getClass().getSimpleName());
            throw new RegistryUnavailableException();
        }
    }

    private <T> T send(String path, Object body, Class<T> type, boolean retry) {
        // QUERY es una lectura con cuerpo: así el CUI no queda en la URL ni en los logs de acceso
        String token = tokens.token();
        var request = tokens.client().method(body == null ? HttpMethod.GET : HttpMethod.valueOf("QUERY"))
                .uri(path).headers(h -> h.setBearerAuth(token));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        try {
            T result = request.retrieve().body(type);
            if (result == null) {
                log.warn("Respuesta vacía de RENAP");
                throw new RegistryUnavailableException();
            }
            return result;
        } catch (RestClientResponseException failure) {
            if (failure.getStatusCode().value() != 401) {
                throw failure;
            }
            tokens.invalidate(token);
            if (!retry) {
                throw failure;
            }
            log.warn("RENAP respondió 401, se renovará el token una vez");
            return send(path, body, type, false);
        }
    }
}
