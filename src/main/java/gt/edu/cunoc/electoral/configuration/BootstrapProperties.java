package gt.edu.cunoc.electoral.configuration;

import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("electoral.bootstrap")
public record BootstrapProperties(
        @NotBlank String adminUsername,
        @NotBlank String adminPassword,
        @NotEmpty List<@NotBlank String> reviewers) {
    @Override
    public String toString() {
        return "BootstrapProperties[protegido]";
    }
}
