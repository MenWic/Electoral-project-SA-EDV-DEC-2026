package gt.edu.cunoc.electoral.gateway;

import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.core5.util.Timeout;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpComponentsClientHttpRequestFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// El cliente Apache repite por su cuenta una petición sin cuerpo que recibe 503. Aquí cada petición sale una sola vez:
// solo quien llama sabe si su operación se puede repetir
// Cada petición la atiende un hilo virtual, así que lo único que limita cuántas avanzan a la vez es este pool. Tiene un
// cupo por servicio para que uno lento no se quede con las conexiones de los demás
@Configuration(proxyBeanMethods = false)
class HttpClientConfig {
    @Bean
    HttpComponentsClientHttpRequestFactoryBuilder requestFactoryBuilder(ConnectionProperties connections) {
        return ClientHttpRequestFactoryBuilder.httpComponents()
                .withConnectionManagerCustomizer(pool -> pool
                        .setMaxConnPerRoute(connections.maxPerService())
                        .setMaxConnTotal(connections.maxTotal()))
                .withDefaultRequestConfigCustomizer(request -> request
                        .setConnectionRequestTimeout(Timeout.of(connections.waitLimit())))
                .withHttpClientCustomizer(HttpClientBuilder::disableAutomaticRetries);
    }
}
