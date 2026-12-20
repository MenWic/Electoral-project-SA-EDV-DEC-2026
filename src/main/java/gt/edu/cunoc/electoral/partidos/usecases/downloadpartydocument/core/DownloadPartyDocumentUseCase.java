package gt.edu.cunoc.electoral.partidos.usecases.downloadpartydocument.core;

import gt.edu.cunoc.electoral.partidos.core.Download;
import gt.edu.cunoc.electoral.partidos.core.RequestReader;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import org.springframework.stereotype.Service;

// Caso de uso DownloadPartyDocument.
@Service
public class DownloadPartyDocumentUseCase {
    private final RequestReader service;

    public DownloadPartyDocumentUseCase(RequestReader service) {
        this.service = service;
    }

    public Download execute(DownloadPartyDocumentQuery input) {
        return service.download(RequestType.PARTY, input.id(), FileKind.LEGAL_DOCUMENT, input.actor());
    }
}
