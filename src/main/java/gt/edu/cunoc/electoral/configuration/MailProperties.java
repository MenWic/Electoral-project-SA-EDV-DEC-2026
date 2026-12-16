package gt.edu.cunoc.electoral.configuration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("electoral.mail")
public record MailProperties(
        @Email @NotBlank String from) {
}
