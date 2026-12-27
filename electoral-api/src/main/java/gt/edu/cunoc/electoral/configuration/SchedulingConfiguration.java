package gt.edu.cunoc.electoral.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Habilita las tareas programadas: el envío de los eventos guardados en el Outbox
@Configuration
@EnableScheduling
class SchedulingConfiguration {
}
