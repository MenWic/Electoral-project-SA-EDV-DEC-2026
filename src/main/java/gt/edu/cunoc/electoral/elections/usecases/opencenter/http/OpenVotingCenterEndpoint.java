package gt.edu.cunoc.electoral.elections.usecases.opencenter.http;

import gt.edu.cunoc.electoral.elections.usecases.opencenter.core.OpenVotingCenterCommand;
import gt.edu.cunoc.electoral.elections.usecases.opencenter.core.OpenVotingCenterResult;
import gt.edu.cunoc.electoral.elections.usecases.opencenter.core.OpenVotingCenterUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso.
@RestController
class OpenVotingCenterEndpoint {
    private final OpenVotingCenterUseCase useCase;

    OpenVotingCenterEndpoint(OpenVotingCenterUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{electionCode}/centers")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OpenVotingCenterResponse> open(@PathVariable String electionCode,
            @Valid @RequestBody OpenVotingCenterRequest request) {
        OpenVotingCenterResult result = useCase.execute(OpenVotingCenterWebMapper.toCommand(electionCode, request));
        return ResponseEntity.created(URI.create("/api/v1/elections/" + electionCode + "/centers/" + result.code()))
                .body(OpenVotingCenterWebMapper.toResponse(result));
    }

    private record OpenVotingCenterRequest(
            @NotBlank(message = "El código es obligatorio")
            @Pattern(regexp = "[A-Za-z0-9-]{1,20}", message = "El código admite hasta 20 letras, números o guiones")
            String code,

            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
            String name,

            @NotBlank(message = "La dirección es obligatoria")
            @Size(max = 200, message = "La dirección admite como máximo 200 caracteres")
            String address,

            @NotBlank(message = "El departamento es obligatorio")
            @Pattern(regexp = "\\d{2}", message = "El departamento es un código de 2 dígitos de RENAP")
            String departmentCode,

            @NotBlank(message = "El municipio es obligatorio")
            @Pattern(regexp = "\\d{4}", message = "El municipio es un código de 4 dígitos de RENAP")
            String municipalityCode) {
    }

    private record OpenVotingCenterResponse(String code, String name, String address, String departmentCode,
            String municipalityCode) {
    }

    // Traduce entre el contrato HTTP y el contrato del caso de uso.
    private static final class OpenVotingCenterWebMapper {
        private OpenVotingCenterWebMapper() { }

        static OpenVotingCenterCommand toCommand(String electionCode, OpenVotingCenterRequest request) {
            return new OpenVotingCenterCommand(electionCode, request.code(), request.name(), request.address(),
                    request.departmentCode(), request.municipalityCode());
        }

        static OpenVotingCenterResponse toResponse(OpenVotingCenterResult result) {
            return new OpenVotingCenterResponse(result.code(), result.name(), result.address(),
                    result.departmentCode(), result.municipalityCode());
        }
    }
}
