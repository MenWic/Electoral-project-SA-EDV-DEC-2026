package gt.edu.cunoc.electoral.partidos.usecases.registerparty.http;

import gt.edu.cunoc.electoral.partidos.core.Documents;
import gt.edu.cunoc.electoral.partidos.core.PartyFields;
import gt.edu.cunoc.electoral.partidos.core.SubmissionResult;
import gt.edu.cunoc.electoral.partidos.usecases.registerparty.core.RegisterPartyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.registerparty.core.RegisterPartyUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// Contrato HTTP de RegisterParty.
@RestController
class RegisterPartyEndpoint {
    private final RegisterPartyUseCase useCase;

    RegisterPartyEndpoint(RegisterPartyUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{code}/parties")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<SubmissionResult> execute(@PathVariable String code, @Valid @ModelAttribute Request
                request, Authentication caller) throws IOException {
        var input = new RegisterPartyCommand(code, Actor.from(caller), WebMapper.fields(request),
                WebMapper.files(request));
        SubmissionResult result = useCase.execute(input);
        return ResponseEntity.created(URI.create("/api/v1/parties/" + result.id())).body(result);
    }

    private record Request(
            @NotBlank(message = "Indique el nombre") @Size(max = 100, message = "Máximo 100 caracteres") String name,
            @NotBlank(message = "Indique las siglas") @Size(max = 10, message = "Máximo 10 caracteres") String acronym,
            @NotNull(message = "Indique el teléfono")
            @Pattern(regexp = "[0-9]{8}", message = "Se requieren ocho dígitos") String phone,
            @NotNull(message = "El archivo es obligatorio") MultipartFile logo,
            @NotNull(message = "El archivo es obligatorio") MultipartFile legalDocument) { }

    // Los puertos internos reciben bytes, nunca objetos multipart de Spring.
    private static final class WebMapper {
        private WebMapper() { }

        static PartyFields fields(Request r) {
            return new PartyFields(r.name(), r.acronym(), r.phone());
        }

        static Documents files(Request r) throws IOException {
            return new Documents(bytes(r.logo()), bytes(r.legalDocument()));
        }

        private static byte[] bytes(MultipartFile file) throws IOException {
            return file == null ? null : file.getBytes();
        }
    }
}
