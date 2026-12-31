package gt.edu.cunoc.electoral.civilregistry.infrastructure.renap;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ITerritoryCatalog;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

// Verifica el arranque con los adaptadores reales sin realizar llamadas externas
@SpringBootTest(properties = "spring.rabbitmq.listener.simple.auto-startup=false")
@Import(RealRegistryContextTests.Database.class)
class RealRegistryContextTests {
    @Autowired
    private ICitizenRegistry citizens;

    @Autowired
    private ITerritoryCatalog catalog;

    @Test
    void wiresProductionAdapters() {
        assertInstanceOf(RenapCitizenRegistry.class, citizens);
        assertInstanceOf(RenapTerritoryCatalog.class, catalog);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Database {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:17");
        }
    }
}
