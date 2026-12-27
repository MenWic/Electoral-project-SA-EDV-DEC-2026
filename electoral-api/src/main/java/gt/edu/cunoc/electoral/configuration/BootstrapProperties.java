package gt.edu.cunoc.electoral.configuration;

import gt.edu.cunoc.electoral.shared.values.Cui;
import java.util.List;
import java.util.HashSet;
import java.nio.charset.StandardCharsets;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// Cuentas del personal que se crean al arrancar. Un usuario no puede parecer un CUI, porque el inicio de sesión los
// distingue por su forma, ni llevar los separadores : y , de la lista de revisores
@Validated
@ConfigurationProperties("electoral.bootstrap")
public record BootstrapProperties(
        @NotBlank String adminUsername,
        @NotBlank String adminPassword,
        @NotEmpty List<@NotBlank String> reviewers) {
    @AssertTrue(message = "Revise el usuario administrativo y los pares únicos usuario:contraseña de REVIEWERS")
    public boolean isStaffValid() {
        if (!validUsername(adminUsername) || !validPassword(adminPassword) || reviewers == null) {
            return false;
        }
        var names = new HashSet<String>();
        names.add(adminUsername);
        for (String entry : reviewers) {
            String[] parts = entry == null ? new String[0] : entry.split(":", 2);
            if (parts.length != 2 || !validUsername(parts[0]) || !validPassword(parts[1]) || !names.add(parts[0])) {
                return false;
            }
        }
        return true;
    }

    private boolean validUsername(String name) {
        return name != null && name.matches("[^:,\\s]{1,100}") && !Cui.isValid(name);
    }

    // BCrypt admite hasta 72 bytes: aquí se detecta al arrancar, con un mensaje que dice qué revisar
    private boolean validPassword(String password) {
        return password != null && !password.isBlank() && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    public String toString() {
        return "BootstrapProperties[protegido]";
    }
}
