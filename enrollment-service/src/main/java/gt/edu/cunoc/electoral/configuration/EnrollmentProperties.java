package gt.edu.cunoc.electoral.configuration;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// timeLimit: toda la solicitud. seatCallLimit: lo que puede tardar reservar o liberar con sus reintentos; si no cabe
// en lo que queda de la solicitud, la llamada no se inicia
@Validated
@ConfigurationProperties("electoral.enrollment")
public record EnrollmentProperties(@NotNull Duration timeLimit, @NotNull Duration seatCallLimit,
        @NotNull Duration recoveryInterval) {
}
