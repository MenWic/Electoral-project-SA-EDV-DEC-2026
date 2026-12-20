package gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacydocument.core;

import gt.edu.cunoc.electoral.partidos.core.Download;
import gt.edu.cunoc.electoral.partidos.core.RequestReader;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import org.springframework.stereotype.Service;

// Caso de uso DownloadCandidacyDocument.
@Service
public class DownloadCandidacyDocumentUseCase {
    private final RequestReader service;

    public DownloadCandidacyDocumentUseCase(RequestReader service) {
        this.service = service;
    }

    public Download execute(DownloadCandidacyDocumentQuery input) {
        return service.download(RequestType.CANDIDACY, input.id(), FileKind.LEGAL_DOCUMENT, input.actor());
    }
}
