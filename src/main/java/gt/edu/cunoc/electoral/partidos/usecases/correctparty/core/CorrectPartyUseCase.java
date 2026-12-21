package gt.edu.cunoc.electoral.partidos.usecases.correctparty.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.partidos.core.RequestFiles;
import gt.edu.cunoc.electoral.partidos.core.RequestFiles.NewFile;
import gt.edu.cunoc.electoral.partidos.core.exception.DuplicateRequestException;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueryRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.RequestStatus;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import java.time.Clock;
import java.util.Arrays;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

// Caso de uso "corregir partido": solo el representante y solo si está OBSERVADO; vuelve a PENDIENTE
@Service
@Slf4j
public class CorrectPartyUseCase {
    private final IElectionGuard guard;
    private final IPartyRepository parties;
    private final IRequestQueryRepository queries;
    private final IReviewRecordRepository reviews;
    private final RequestFiles files;
    private final Clock clock;

    public CorrectPartyUseCase(IElectionGuard guard, IPartyRepository parties, IRequestQueryRepository queries,
            IReviewRecordRepository reviews, RequestFiles files, Clock clock) {
        this.guard = guard;
        this.parties = parties;
        this.queries = queries;
        this.reviews = reviews;
        this.files = files;
        this.clock = clock;
    }

    public RequestStatus execute(CorrectPartyCommand command) {
        Long representativeId = command.representative().accountId();
        Party current = parties.get(command.partyId());
        current.requireRepresentative(representativeId);
        current.review().requireEditable();
        guard.check(current.electionId(), ElectionOperation.REGISTER_PARTY);
        NewFile logo = files.prepare(FileKind.LOGO, command.logo());
        NewFile legalDocument = files.prepare(FileKind.LEGAL_DOCUMENT, command.legalDocument());
        if (queries.isPartyTaken(current.electionId(), current.id(), command.name(), command.acronym(),
                representativeId)) {
            throw new DuplicateRequestException("Nombre o siglas ya inscritos en esta elección.");
        }

        Party saved = files.uploadThenSave(Arrays.asList(logo, legalDocument), uploaded -> {
            guard.lockAndCheck(current.electionId(), ElectionOperation.REGISTER_PARTY);
            Party locked = parties.lock(current.id());
            Party corrected = locked.correct(command.name(), command.acronym(), command.phone(),
                    uploaded.replace(logo, locked.logoFileId()),
                    uploaded.replace(legalDocument, locked.legalDocumentFileId()), clock.instant());
            Party stored = parties.save(corrected);
            reviews.append(RequestType.PARTY, stored.id(), corrected.review().pendingRecords());
            return stored;
        });
        log.info("Partido {} corregido y enviado otra vez a revisión", saved.id());
        return new RequestStatus(saved.id(), saved.review().status());
    }
}
