package gt.edu.cunoc.electoral.identity.usecases.login.http;

import gt.edu.cunoc.electoral.identity.usecases.login.core.LoginCommand;
import gt.edu.cunoc.electoral.identity.usecases.login.core.LoginResult;
import gt.edu.cunoc.electoral.identity.usecases.login.core.LoginUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Acceso público de ciudadanos y personal
@RestController
@Tag(name = "Autenticación")
class LoginEndpoint {
    private final LoginUseCase useCase;

    LoginEndpoint(LoginUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/auth/login")
    @Operation(summary = "Iniciar sesión",
            description = "Ciudadano con CUI o personal con usuario. Devuelve el accessToken para Authorize.")
    @ApiResponse(responseCode = "200", description = "Token de acceso")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "401", description = "Credenciales incorrectas")
    @PreAuthorize("permitAll()")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResult result = useCase.execute(WebMapper.toCommand(request));
        return ResponseEntity.ok(WebMapper.toResponse(result));
    }

    private record LoginRequest(
            @Schema(description = "CUI del ciudadano o usuario del personal", example = "admin")
            @NotBlank(message = "El identificador es obligatorio") String identifier,
            @Schema(description = "Contraseña de la cuenta", example = "Secreta123")
            @NotBlank(message = "La contraseña es obligatoria")
            @Size(max = 72, message = "La contraseña admite hasta 72 caracteres") String password) {

        @AssertTrue(message = "La contraseña excede el límite de 72 bytes de BCrypt")
        @Schema(hidden = true)
        public boolean isPasswordWithinLimit() {
            return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
        }

        @Override
        public String toString() {
            return "LoginRequest[protegido]";
        }
    }

    private record LoginResponse(
            @Schema(description = "JWT para el encabezado Authorization", example = "eyJhbGciOiJIUzI1NiJ9...")
            String accessToken,
            @Schema(description = "Tipo de token", example = "Bearer") String tokenType,
            @Schema(description = "Segundos de validez del token", example = "3600") long expiresIn,
            @Schema(description = "Rol de la cuenta: CITIZEN, REVIEWER o ADMIN", example = "CITIZEN") String role) { }

    // Traduce entre los contratos web y de aplicación
    private static final class WebMapper {
        private WebMapper() { }

        static LoginCommand toCommand(LoginRequest request) {
            return new LoginCommand(request.identifier(), request.password());
        }

        static LoginResponse toResponse(LoginResult result) {
            return new LoginResponse(result.accessToken(), result.tokenType(),
                    result.expiresIn(), result.role());
        }
    }
}
