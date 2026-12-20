package gt.edu.cunoc.electoral.identity.usecases.login.http;

import gt.edu.cunoc.electoral.identity.usecases.login.core.LoginCommand;
import gt.edu.cunoc.electoral.identity.usecases.login.core.LoginResult;
import gt.edu.cunoc.electoral.identity.usecases.login.core.LoginUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Acceso público de ciudadanos y personal.
@RestController
class LoginEndpoint {
    private final LoginUseCase useCase;

    LoginEndpoint(LoginUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/auth/login")
    public ResponseEntity<Response> login(@Valid @RequestBody Request request) {
        LoginResult result = useCase.execute(WebMapper.toCommand(request));
        return ResponseEntity.ok(WebMapper.toResponse(result));
    }

    private record Request(
            @NotBlank(message = "El identificador es obligatorio") String identifier,
            @NotBlank(message = "La contraseña es obligatoria")
            @Size(max = 72, message = "La contraseña admite hasta 72 caracteres") String password) {

        @AssertTrue(message = "La contraseña excede el límite de 72 bytes de BCrypt")
        public boolean isPasswordWithinLimit() {
            return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
        }

        @Override
        public String toString() {
            return "Request[protegido]";
        }
    }

    private record Response(String accessToken, String tokenType, long expiresIn, String role) { }

    // Traduce entre los contratos web y de aplicación.
    private static final class WebMapper {
        private WebMapper() { }

        static LoginCommand toCommand(Request request) {
            return new LoginCommand(request.identifier(), request.password());
        }

        static Response toResponse(LoginResult result) {
            return new Response(result.accessToken(), result.tokenType(),
                    result.expiresIn(), result.role());
        }
    }
}
