package gt.edu.cunoc.electoral;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FlywayMigrationTests {
    @Autowired
    private JdbcClient jdbc;

    @Test
    void createsModuleSchemas() {
        assertThat(jdbc.sql("select schema_name from information_schema.schemata")
                .query(String.class).list()).contains("elections", "partidos", "voting",
                        "results", "identity", "messaging")
                .doesNotContain("notifications", "padron");
    }

    @Test
    void recordsFirstMigration() {
        assertThat(jdbc.sql("select success from elections.flyway_schema_history where version = '1'")
                .query(Boolean.class).single()).isTrue();
    }
}
