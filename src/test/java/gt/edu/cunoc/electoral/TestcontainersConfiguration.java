package gt.edu.cunoc.electoral;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.testcontainers.postgresql.PostgreSQLContainer;

// Toda prueba de integración levanta PostgreSQL real y RENAP falso.
@TestConfiguration(proxyBeanMethods = false)
@Import({FakeCivilRegistryConfiguration.class, FakeFileStorageConfiguration.class})
public class TestcontainersConfiguration {
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:17");
    }
}
