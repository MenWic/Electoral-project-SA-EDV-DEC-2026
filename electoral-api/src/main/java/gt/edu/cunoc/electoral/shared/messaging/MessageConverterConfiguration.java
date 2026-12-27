package gt.edu.cunoc.electoral.shared.messaging;

import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

// Los mensajes viajan como JSON, no como objetos serializados de Java
@Configuration(proxyBeanMethods = false)
class MessageConverterConfiguration {
    @Bean
    JacksonJsonMessageConverter messageConverter(JsonMapper json) {
        return new JacksonJsonMessageConverter(json);
    }
}
