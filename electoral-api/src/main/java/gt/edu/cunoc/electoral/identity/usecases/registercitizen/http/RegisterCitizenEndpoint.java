package gt.edu.cunoc.electoral.identity.usecases.registercitizen.http;

import gt.edu.cunoc.electoral.identity.usecases.registercitizen.core.RegisterCitizenCommand;
import gt.edu.cunoc.electoral.identity.usecases.registercitizen.core.RegisterCitizenResult;
import gt.edu.cunoc.electoral.identity.usecases.registercitizen.core.RegisterCitizenUseCase;
import gt.edu.cunoc.electoral.shared.values.Cui;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Registro público de ciudadanos
@RestController
@Tag(name = "Autenticación")
class RegisterCitizenEndpoint {
    private final RegisterCitizenUseCase useCase;

    RegisterCitizenEndpoint(RegisterCitizenUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/auth/register")
    @Operation(summary = "Registrar ciudadano", description = "El CUI debe existir y estar habilitado en RENAP.")
    @ApiResponse(responseCode = "201", description = "Cuenta creada")
    @ApiResponse(responseCode = "409", description = "El ciudadano ya tiene una cuenta")
    @ApiResponse(responseCode = "422", description = "El CUI no existe en RENAP o no está habilitado")
    @ApiResponse(responseCode = "503", description = "RENAP no disponible")
    @PreAuthorize("permitAll()")
    public ResponseEntity<RegisterCitizenResponse> register(@Valid @RequestBody RegisterCitizenRequest request) {
        RegisterCitizenResult result = useCase.execute(WebMapper.toCommand(request));
        return ResponseEntity.status(201).body(WebMapper.toResponse(result));
    }

    private record RegisterCitizenRequest(
            @Schema(description = "CUI del ciudadano, 13 dígitos", example = "1234567890101")
            @NotBlank(message = "El CUI es obligatorio")
            @Pattern(regexp = Cui.FORMAT, message = "El CUI debe tener 13 dígitos") String cui,
            @Schema(description = "Correo que recibirá los avisos", example = "ana@example.com")
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no es válido")
            @Size(max = 254, message = "El correo admite hasta 254 caracteres") String email,
            @Schema(description = "De 8 a 72 caracteres", example = "Secreta123")
            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 8, max = 72, message = "La contraseña admite entre 8 y 72 caracteres") String password) {

        @AssertTrue(message = "La contraseña excede el límite de 72 bytes de BCrypt")
        @Schema(hidden = true)
        public boolean isPasswordWithinLimit() {
            return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
        }

        @Override
        public String toString() {
            return "RegisterCitizenRequest[protegido]";
        }
    }

    private record RegisterCitizenResponse(
            @Schema(description = "Id de la cuenta", example = "61") Long id,
            @Schema(description = "CUI, 13 dígitos", example = "1234567890101") String cui,
            @Schema(description = "Correo de contacto", example = "ana@example.com") String email) { }

    // Traduce entre los contratos web y de aplicación
    private static final class WebMapper {
        private WebMapper() { }

        static RegisterCitizenCommand toCommand(RegisterCitizenRequest request) {
            return new RegisterCitizenCommand(request.cui(), request.email(), request.password());
        }

        static RegisterCitizenResponse toResponse(RegisterCitizenResult result) {
            return new RegisterCitizenResponse(result.id(), result.cui(), result.email());
        }
    }
}
