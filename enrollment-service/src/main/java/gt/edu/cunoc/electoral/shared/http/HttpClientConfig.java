package gt.edu.cunoc.electoral.shared.http;

import java.net.http.HttpClient;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.JdkClientHttpRequestFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// El cliente Apache, que llega con Eureka, repite por su cuenta lo que recibe 503. El del JDK envía cada petición una
// sola vez: solo reintenta el adaptador, que sabe si su operación se puede repetir
@Configuration(proxyBeanMethods = false)
class HttpClientConfig {
    @Bean
    JdkClientHttpRequestFactoryBuilder requestFactoryBuilder() {
        return ClientHttpRequestFactoryBuilder.jdk()
                .withHttpClientCustomizer(client -> client.version(HttpClient.Version.HTTP_1_1));
    }
}
