package gt.edu.cunoc.electoral.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Habilita la tarea que envía el Outbox
@Configuration
@EnableScheduling
class SchedulingConfiguration {
}
