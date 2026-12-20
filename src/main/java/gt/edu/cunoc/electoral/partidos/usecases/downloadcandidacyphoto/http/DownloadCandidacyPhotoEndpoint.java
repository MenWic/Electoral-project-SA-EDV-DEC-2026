package gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacyphoto.http;

import gt.edu.cunoc.electoral.partidos.core.Download;
import gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacyphoto.core.DownloadCandidacyPhotoQuery;
import gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacyphoto.core.DownloadCandidacyPhotoUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Contrato HTTP de DownloadCandidacyPhoto.
@RestController
class DownloadCandidacyPhotoEndpoint {
    private final DownloadCandidacyPhotoUseCase useCase;

    DownloadCandidacyPhotoEndpoint(DownloadCandidacyPhotoUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/candidacies/{id}/photo")
    public ResponseEntity<byte[]> execute(@PathVariable Long id, Authentication caller) {
        var input = new DownloadCandidacyPhotoQuery(id, Actor.optionalFrom(caller));
        Download result = useCase.execute(input);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(result.contentType()))
                .header("Cache-Control", "private, no-store")
                .body(result.bytes());
    }
}
