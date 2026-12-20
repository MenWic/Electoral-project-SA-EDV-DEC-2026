package gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacydocument.core;

import gt.edu.cunoc.electoral.partidos.core.RequestAccess;
import gt.edu.cunoc.electoral.partidos.core.RequestFiles;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.FileContent;
import gt.edu.cunoc.electoral.partidos.domain.Candidacy;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import org.springframework.stereotype.Service;

// Caso de uso "descargar documento legal de la candidatura": solo representante, revisor y admin
@Service
public class DownloadCandidacyDocumentUseCase {
    private final IPartyRepository parties;
    private final ICandidacyRepository candidacies;
    private final RequestFiles files;

    public DownloadCandidacyDocumentUseCase(IPartyRepository parties, ICandidacyRepository candidacies,
            RequestFiles files) {
        this.parties = parties;
        this.candidacies = candidacies;
        this.files = files;
    }

    public FileContent execute(DownloadCandidacyDocumentQuery query) {
        Candidacy candidacy = candidacies.get(query.candidacyId());
        Party party = parties.get(candidacy.partyId());
        RequestAccess.requirePrivateAccess(party, query.viewer());
        return files.download(candidacy.legalDocumentFileId(), FileKind.LEGAL_DOCUMENT);
    }
}
