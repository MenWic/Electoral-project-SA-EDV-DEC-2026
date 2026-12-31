package gt.edu.cunoc.electoral.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Habilita las tareas programadas: el envío del Outbox y la recuperación de las SAGA
@Configuration
@EnableScheduling
class SchedulingConfiguration {
}
