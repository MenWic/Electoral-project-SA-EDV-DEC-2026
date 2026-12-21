package gt.edu.cunoc.electoral.partidos.usecases.downloadpartylogo.core;

import gt.edu.cunoc.electoral.partidos.core.RequestAccess;
import gt.edu.cunoc.electoral.partidos.core.RequestFiles;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.FileContent;

import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import org.springframework.stereotype.Service;

// Caso de uso "descargar logo": público si el partido está aprobado
@Service
public class DownloadPartyLogoUseCase {
    private final IPartyRepository parties;
    private final RequestFiles files;

    public DownloadPartyLogoUseCase(IPartyRepository parties, RequestFiles files) {
        this.parties = parties;
        this.files = files;
    }

    public FileContent execute(DownloadPartyLogoQuery query) {
        Party party = parties.get(query.partyId());
        RequestAccess.requireVisible(party, party.review(), query.viewer());
        return files.download(party.logoFileId(), FileKind.LOGO);
    }
}
