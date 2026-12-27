package gt.edu.cunoc.electoral.shared.http;

import gt.edu.cunoc.electoral.shared.security.ServiceTokenIssuer;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;

// Lo que lleva toda llamada a otro servicio: un token firmado para ese destino y el traceId de la petición
@Configuration(proxyBeanMethods = false)
class ServiceCallsConfiguration {
    @Bean
    RestClientHttpServiceGroupConfigurer serviceCredentials(ServiceTokenIssuer tokens) {
        return groups -> groups.forEachClient((group, client) ->
                client.requestInterceptor((request, body, execution) -> {
                    request.getHeaders().setBearerAuth(tokens.issueFor(group.name()));
                    String traceId = MDC.get("traceId");
                    if (traceId != null) {
                        request.getHeaders().set("X-Trace-Id", traceId);
                    }
                    return execution.execute(request, body);
                }));
    }
}
