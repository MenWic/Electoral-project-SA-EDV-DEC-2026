package gt.edu.cunoc.electoral.partidos.usecases.downloadpartylogo.http;

import gt.edu.cunoc.electoral.partidos.core.Download;
import gt.edu.cunoc.electoral.partidos.usecases.downloadpartylogo.core.DownloadPartyLogoQuery;
import gt.edu.cunoc.electoral.partidos.usecases.downloadpartylogo.core.DownloadPartyLogoUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Contrato HTTP de DownloadPartyLogo.
@RestController
class DownloadPartyLogoEndpoint {
    private final DownloadPartyLogoUseCase useCase;

    DownloadPartyLogoEndpoint(DownloadPartyLogoUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/parties/{id}/logo")
    public ResponseEntity<byte[]> execute(@PathVariable Long id, Authentication caller) {
        var input = new DownloadPartyLogoQuery(id, Actor.optionalFrom(caller));
        Download result = useCase.execute(input);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(result.contentType()))
                .header("Cache-Control", "private, no-store")
                .body(result.bytes());
    }
}
