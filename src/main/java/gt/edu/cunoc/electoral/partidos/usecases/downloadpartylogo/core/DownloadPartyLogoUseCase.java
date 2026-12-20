package gt.edu.cunoc.electoral.partidos.usecases.downloadpartylogo.core;

import gt.edu.cunoc.electoral.partidos.core.Download;
import gt.edu.cunoc.electoral.partidos.core.RequestReader;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import org.springframework.stereotype.Service;

// Caso de uso DownloadPartyLogo.
@Service
public class DownloadPartyLogoUseCase {
    private final RequestReader service;

    public DownloadPartyLogoUseCase(RequestReader service) {
        this.service = service;
    }

    public Download execute(DownloadPartyLogoQuery input) {
        return service.download(RequestType.PARTY, input.id(), FileKind.LOGO, input.actor());
    }
}
