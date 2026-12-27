package gt.edu.cunoc.electoral.gateway;

import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpComponentsClientHttpRequestFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// El cliente Apache repite por su cuenta una petición sin cuerpo que recibe 503. Aquí cada petición sale una sola vez:
// solo quien llama sabe si su operación se puede repetir
@Configuration(proxyBeanMethods = false)
class HttpClientConfig {
    @Bean
    HttpComponentsClientHttpRequestFactoryBuilder requestFactoryBuilder() {
        return ClientHttpRequestFactoryBuilder.httpComponents()
                .withHttpClientCustomizer(HttpClientBuilder::disableAutomaticRetries);
    }
}
