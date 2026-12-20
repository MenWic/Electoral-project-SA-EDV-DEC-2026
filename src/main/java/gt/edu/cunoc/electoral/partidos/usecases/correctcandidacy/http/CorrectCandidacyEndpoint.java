package gt.edu.cunoc.electoral.partidos.usecases.correctcandidacy.http;

import gt.edu.cunoc.electoral.partidos.core.CandidateFields;
import gt.edu.cunoc.electoral.partidos.core.Documents;
import gt.edu.cunoc.electoral.partidos.core.SubmissionResult;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.usecases.correctcandidacy.core.CorrectCandidacyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.correctcandidacy.core.CorrectCandidacyUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.io.IOException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// Contrato HTTP de CorrectCandidacy.
@RestController
class CorrectCandidacyEndpoint {
    private final CorrectCandidacyUseCase useCase;

    CorrectCandidacyEndpoint(CorrectCandidacyUseCase useCase) {
        this.useCase = useCase;
    }

    @PutMapping("/api/v1/candidacies/{id}")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<SubmissionResult> execute(@PathVariable Long id, @Valid @ModelAttribute Request request,
                Authentication caller) throws IOException {
        var input = new CorrectCandidacyCommand(id, Actor.from(caller), WebMapper.fields(request),
                WebMapper.files(request));
        SubmissionResult result = useCase.execute(input);
        return ResponseEntity.ok(result);
    }

    private record Request(
            @NotNull(message = "Indique el CUI")
            @Pattern(regexp = "[0-9]{13}", message = "Se requieren trece dígitos") String candidateCui,
            @NotNull(message = "Indique el cargo") Position position,
            @Pattern(regexp = "[0-9]{4}", message = "Se requieren cuatro dígitos") String municipalityCode,
            MultipartFile photo,
            MultipartFile legalDocument) { }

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
