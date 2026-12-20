package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.partidos.core.exception.RequestNotFoundException;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IFileStorage;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueries;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IStoredFileRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidateView;
import gt.edu.cunoc.electoral.partidos.core.readmodel.OwnRequests;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import gt.edu.cunoc.electoral.partidos.core.readmodel.RequestHistory;
import gt.edu.cunoc.electoral.partidos.domain.Candidacy;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import gt.edu.cunoc.electoral.partidos.domain.ReviewProcess;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.partidos.domain.StoredFile;
import gt.edu.cunoc.electoral.shared.errors.ForbiddenException;
import gt.edu.cunoc.electoral.shared.errors.InvalidInputException;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

// Aplica la visibilidad antes de consultar historiales o recuperar objetos.
@Component
public class RequestReader {
    private final IElectionLookup elections;
    private final IPartyRepository parties;
    private final ICandidacyRepository candidates;
    private final IReviewRecordRepository reviews;
    private final IStoredFileRepository files;
    private final IFileStorage storage;
    private final IRequestQueries queries;

    public RequestReader(IElectionLookup elections, IPartyRepository parties, ICandidacyRepository candidates,
            IReviewRecordRepository reviews, IStoredFileRepository files, IFileStorage storage, IRequestQueries
            queries) {
        this.elections = elections;
        this.parties = parties;
        this.candidates = candidates;
        this.reviews = reviews;
        this.files = files;
        this.storage = storage;
        this.queries = queries;
    }

    public Object party(Long id, Optional<Actor> actor) {
        Party party = parties.get(id);
        boolean privileged = visible(party, party.review(), actor, false);
        var view = new PartyView(id, party.name(), party.acronym(), party.phone(), party.review().status().name());
        return privileged ? new RequestHistory(view, reviews.history(RequestType.PARTY, id)) : view;
    }

    public Object candidate(Long id, Optional<Actor> actor) {
        Candidacy candidate = candidates.getCandidate(id);
        boolean privileged = visible(parties.get(candidate.partyId()), candidate.review(), actor, false);
        var view = new CandidateView(id, candidate.partyId(), candidate.candidateNames(), candidate.position().name(),
                candidate.municipalityCode(), candidate.review().status().name());
        return privileged ? new RequestHistory(view, reviews.history(RequestType.CANDIDACY, id)) : view;
    }

    public List<PartyView> parties(String code, ReviewStatus status, Optional<Actor> actor, int page, int size) {
        return queries.parties(election(code), filter(actor, status), null, size, offset(page, size));
    }

    public List<CandidateView> candidates(String code, ReviewStatus status, Optional<Actor> actor, Position position,
            String municipality, int page, int size) {
        return queries.candidates(election(code), filter(actor, status), null, position == null ? null : position.name(),
                municipality, size, offset(page, size));
    }

    public OwnRequests mine(String code, Long account) {
        Long election = election(code);
        var owned = queries.parties(election, null, account, Integer.MAX_VALUE, 0).stream()
                .map(p -> new RequestHistory(p, reviews.history(RequestType.PARTY, p.id()))).toList();
        var nominated = queries.candidates(election, null, account, null, null, Integer.MAX_VALUE, 0).stream()
                .map(c -> new RequestHistory(c, reviews.history(RequestType.CANDIDACY, c.id()))).toList();
        return new OwnRequests(owned, nominated);
    }

    public Download download(RequestType type, Long id, FileKind kind, Optional<Actor> actor) {
        boolean legal = kind == FileKind.LEGAL_DOCUMENT;
        Long file;
        if (type == RequestType.PARTY) {
            Party party = parties.get(id);
            visible(party, party.review(), actor, legal);
            file = legal ? party.legalDocumentFileId() : party.logoFileId();
        } else {
            Candidacy candidate = candidates.getCandidate(id);
            visible(parties.get(candidate.partyId()), candidate.review(), actor, legal);
            file = legal ? candidate.legalDocumentFileId() : candidate.photoFileId();
        }
        StoredFile metadata = files.metadata(file);
        if (metadata.kind() != kind) {
            throw new RequestNotFoundException();
        }
        return new Download(storage.get(metadata.objectKey()), metadata.contentType());
    }

    private long offset(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidInputException("Indique página desde 0 y tamaño entre 1 y 100.");
        }
        return (long) page * size;
    }

    private Long election(String code) {
        return elections.findByCode(code).orElseThrow(ElectionNotFoundException::new).id();
    }

    private boolean privileged(Actor actor) {
        return actor.isAdmin() || "REVIEWER".equals(actor.role());
    }

    private boolean visible(Party party, ReviewProcess process, Optional<Actor> actor, boolean privateOnly) {
        boolean authorized = actor.filter(a -> privileged(a) || ("CITIZEN".equals(a.role())
                && party.representativeAccountId().equals(a.accountId()))).isPresent();
        if (!authorized && (privateOnly || process.status() != ReviewStatus.APROBADO)) {
            throw new RequestNotFoundException();
        }
        return authorized;
    }

    private String filter(Optional<Actor> actor, ReviewStatus status) {
        if (actor.filter(this::privileged).isPresent()) {
            return status == null ? null : status.name();
        }
        if (status != null && status != ReviewStatus.APROBADO) {
            throw new ForbiddenException("Solo se pueden consultar solicitudes aprobadas.");
        }
        return ReviewStatus.APROBADO.name();
    }
}
