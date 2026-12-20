package gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacyphoto.core;

import gt.edu.cunoc.electoral.partidos.core.Download;
import gt.edu.cunoc.electoral.partidos.core.RequestReader;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import org.springframework.stereotype.Service;

// Caso de uso DownloadCandidacyPhoto.
@Service
public class DownloadCandidacyPhotoUseCase {
    private final RequestReader service;

    public DownloadCandidacyPhotoUseCase(RequestReader service) {
        this.service = service;
    }

    public Download execute(DownloadCandidacyPhotoQuery input) {
        return service.download(RequestType.CANDIDACY, input.id(), FileKind.PHOTO, input.actor());
    }
}
