package gt.edu.cunoc.electoral.padron;

import gt.edu.cunoc.electoral.ElectoralApiStub;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.jdbc.core.simple.JdbcClient;

// Estado con el que arranca cada prueba del padrón
public final class EnrollmentFixtures {
    public static final String ELECTION = "GT-2027";
    public static final long ELECTION_ID = 27L;

    private EnrollmentFixtures() { }

    public static void givenProgrammedElection(JdbcClient jdbc, CircuitBreakerRegistry circuits, int seats) {
        jdbc.sql("TRUNCATE padron.enrollments, padron.enrollment_sagas, padron.election_copies CASCADE").update();
        jdbc.sql("""
                INSERT INTO padron.election_copies (election_id, code, enrollment_deadline, starts_at)
                VALUES (:id, :code, now() + interval '10 days', now() + interval '20 days')
                """).param("id", ELECTION_ID).param("code", ELECTION).update();
        ElectoralApiStub.reset(seats);
        circuits.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    public static String cui(long n) {
        return String.format("%013d", 3_000_000_000_000L + n);
    }
}
