package gt.edu.cunoc.electoral.partidos.usecases.registercandidacy.http;

import gt.edu.cunoc.electoral.partidos.core.CandidateFields;
import gt.edu.cunoc.electoral.partidos.core.Documents;
import gt.edu.cunoc.electoral.partidos.core.SubmissionResult;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.usecases.registercandidacy.core.RegisterCandidacyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.registercandidacy.core.RegisterCandidacyUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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

// Contrato HTTP de RegisterCandidacy.
@RestController
class RegisterCandidacyEndpoint {
    private final RegisterCandidacyUseCase useCase;

    RegisterCandidacyEndpoint(RegisterCandidacyUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{code}/candidacies")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<SubmissionResult> execute(@PathVariable String code, @Valid @ModelAttribute Request
                request, Authentication caller) throws IOException {
        var input = new RegisterCandidacyCommand(code, Actor.from(caller), WebMapper.fields(request),
                WebMapper.files(request));
        SubmissionResult result = useCase.execute(input);
        return ResponseEntity.created(URI.create("/api/v1/candidacies/" + result.id())).body(result);
    }

    private record Request(
            @NotNull(message = "Indique el CUI")
            @Pattern(regexp = "[0-9]{13}", message = "Se requieren trece dígitos") String candidateCui,
            @NotNull(message = "Indique el cargo") Position position,
            @Pattern(regexp = "[0-9]{4}", message = "Se requieren cuatro dígitos") String municipalityCode,
            @NotNull(message = "El archivo es obligatorio") MultipartFile photo,
            @NotNull(message = "El archivo es obligatorio") MultipartFile legalDocument) { }

    // Los puertos internos reciben bytes, nunca objetos multipart de Spring.
    private static final class WebMapper {
        private WebMapper() { }

        static CandidateFields fields(Request r) {
            return new CandidateFields(r.candidateCui(), r.position(), r.municipalityCode());
        }

        static Documents files(Request r) throws IOException {
            return new Documents(bytes(r.photo()), bytes(r.legalDocument()));
        }

        private static byte[] bytes(MultipartFile file) throws IOException {
            return file == null ? null : file.getBytes();
        }
    }
}
