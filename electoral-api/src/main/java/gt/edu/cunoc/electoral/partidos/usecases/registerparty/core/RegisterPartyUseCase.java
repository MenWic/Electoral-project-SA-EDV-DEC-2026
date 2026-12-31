package gt.edu.cunoc.electoral.partidos.usecases.registerparty.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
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
import gt.edu.cunoc.electoral.shared.values.Cui;
import java.time.Clock;
import java.util.Arrays;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

// Caso de uso "inscribir partido": un ciudadano lo inscribe con logo y documento legal y queda PENDIENTE
// Sin @Transactional: sube los archivos primero y guarda en una transacción corta con la elección bloqueada
@Service
@Slf4j
public class RegisterPartyUseCase {
    private final IElectionLookup elections;
    private final IElectionGuard guard;
    private final IPartyRepository parties;
    private final IRequestQueryRepository queries;
    private final IReviewRecordRepository reviews;
    private final RequestFiles files;
    private final Clock clock;

    public RegisterPartyUseCase(IElectionLookup elections, IElectionGuard guard, IPartyRepository parties,
            IRequestQueryRepository queries, IReviewRecordRepository reviews, RequestFiles files, Clock clock) {
        this.elections = elections;
        this.guard = guard;
        this.parties = parties;
        this.queries = queries;
        this.reviews = reviews;
        this.files = files;
        this.clock = clock;
    }

    public RequestStatus execute(RegisterPartyCommand command) {
        ElectionSummary election = elections.getByCode(command.electionCode());
        guard.check(election.id(), ElectionOperation.REGISTER_PARTY);
        NewFile logo = files.prepare(FileKind.LOGO, command.logo());
        NewFile legalDocument = files.prepare(FileKind.LEGAL_DOCUMENT, command.legalDocument());
        Long representativeId = command.representative().accountId();
        if (queries.isPartyTaken(election.id(), null, command.name(), command.acronym(), representativeId)) {
            throw new DuplicateRequestException("Nombre, siglas o representante ya inscritos en esta elección.");
        }

        Party saved = files.uploadThenSave(Arrays.asList(logo, legalDocument), uploaded -> {
            guard.lockAndCheck(election.id(), ElectionOperation.REGISTER_PARTY);
            Party party = Party.register(election.id(), command.name(), command.acronym(), command.phone(),
                    representativeId, new Cui(command.representative().cui()), uploaded.save(logo),
                    uploaded.save(legalDocument), clock.instant());
            Party stored = parties.save(party);
            reviews.append(RequestType.PARTY, stored.id(), party.review().pendingRecords());
            return stored;
        });
        log.info("Partido {} inscrito en la elección {}", saved.id(), election.code());
        return new RequestStatus(saved.id(), saved.review().status());
    }
}
