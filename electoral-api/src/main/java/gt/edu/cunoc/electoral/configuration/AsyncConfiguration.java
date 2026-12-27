package gt.edu.cunoc.electoral.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

// Habilita @Async para los correos: corren en otro hilo y no retienen la conexión del trámite que los originó
@Configuration
@EnableAsync
class AsyncConfiguration {
}
