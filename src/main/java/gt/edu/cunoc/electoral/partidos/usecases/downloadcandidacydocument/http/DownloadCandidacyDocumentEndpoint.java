package gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacydocument.http;

import gt.edu.cunoc.electoral.partidos.core.Download;
import gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacydocument.core.DownloadCandidacyDocumentQuery;
import gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacydocument.core.DownloadCandidacyDocumentUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Contrato HTTP de DownloadCandidacyDocument.
@RestController
class DownloadCandidacyDocumentEndpoint {
    private final DownloadCandidacyDocumentUseCase useCase;

    DownloadCandidacyDocumentEndpoint(DownloadCandidacyDocumentUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/candidacies/{id}/legal-document")
    public ResponseEntity<byte[]> execute(@PathVariable Long id, Authentication caller) {
        var input = new DownloadCandidacyDocumentQuery(id, Actor.optionalFrom(caller));
        Download result = useCase.execute(input);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(result.contentType()))
                .header("Cache-Control", "private, no-store")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=documento.pdf")
                .body(result.bytes());
    }
}
