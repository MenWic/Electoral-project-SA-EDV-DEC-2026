package gt.edu.cunoc.electoral;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSender;
import static org.mockito.Mockito.mock;
import org.testcontainers.postgresql.PostgreSQLContainer;

// Toda prueba de integración levanta PostgreSQL real y RENAP falso
@TestConfiguration(proxyBeanMethods = false)
@Import({FakeCivilRegistryConfiguration.class, FakeFileStorageConfiguration.class})
public class TestcontainersConfiguration {
    // Ningún evento de las pruebas debe salir por SMTP
    @Bean
    JavaMailSender testMailSender() {
        return mock(JavaMailSender.class);
    }

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:17");
    }
}
