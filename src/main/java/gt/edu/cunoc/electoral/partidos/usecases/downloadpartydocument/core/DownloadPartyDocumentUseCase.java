package gt.edu.cunoc.electoral.partidos.usecases.downloadpartydocument.core;

import gt.edu.cunoc.electoral.partidos.core.RequestAccess;
import gt.edu.cunoc.electoral.partidos.core.RequestFiles;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.FileContent;

import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import org.springframework.stereotype.Service;

// Caso de uso "descargar documento legal del partido": solo representante, revisor y admin
@Service
public class DownloadPartyDocumentUseCase {
    private final IPartyRepository parties;
    private final RequestFiles files;

    public DownloadPartyDocumentUseCase(IPartyRepository parties, RequestFiles files) {
        this.parties = parties;
        this.files = files;
    }

    public FileContent execute(DownloadPartyDocumentQuery query) {
        Party party = parties.get(query.partyId());
        RequestAccess.requirePrivateAccess(party, query.viewer());
        return files.download(party.legalDocumentFileId(), FileKind.LEGAL_DOCUMENT);
    }
}
