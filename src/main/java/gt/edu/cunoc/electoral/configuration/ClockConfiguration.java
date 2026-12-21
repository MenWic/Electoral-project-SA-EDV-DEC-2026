package gt.edu.cunoc.electoral.configuration;

import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Reloj único de la aplicación en hora de Guatemala; las pruebas lo reemplazan por uno fijo
@Configuration(proxyBeanMethods = false)
class ClockConfiguration {
    @Bean
    Clock clock() {
        return Clock.system(GuatemalaTime.ZONE);
    }
}
