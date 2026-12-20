package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IVotingStructureLookup;
import gt.edu.cunoc.electoral.partidos.core.exception.DuplicateRequestException;
import gt.edu.cunoc.electoral.partidos.core.exception.IneligibleException;
import gt.edu.cunoc.electoral.partidos.core.exception.InvalidReviewException;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueries;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.domain.Candidacy;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import gt.edu.cunoc.electoral.partidos.domain.ReviewProcess;
import gt.edu.cunoc.electoral.shared.errors.ForbiddenException;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.time.Clock;
import org.springframework.stereotype.Component;

// Reglas comunes al alta y reenvío. Las llamadas externas preceden a los bloqueos.
@Component
public class Submissions {
    private final IElectionLookup elections;
    private final IElectionGuard guard;
    private final IVotingStructureLookup structure;
    private final ICitizenRegistry registry;
    private final IPartyRepository parties;
    private final ICandidacyRepository candidates;
    private final IReviewRecordRepository reviews;
    private final IRequestQueries queries;
    private final Uploads uploads;
    private final Clock clock;

    public Submissions(IElectionLookup elections, IElectionGuard guard, IVotingStructureLookup structure,
            ICitizenRegistry registry, IPartyRepository parties, ICandidacyRepository candidates,
            IReviewRecordRepository reviews, IRequestQueries queries, Uploads uploads, Clock clock) {
        this.elections = elections;
        this.guard = guard;
        this.structure = structure;
        this.registry = registry;
        this.parties = parties;
        this.candidates = candidates;
        this.reviews = reviews;
        this.queries = queries;
        this.uploads = uploads;
        this.clock = clock;
    }

    public SubmissionResult party(String code, Long id, Actor actor, PartyFields fields, Documents documents) {
        Party previous = id == null ? null : parties.get(id);
        if (previous != null) {
            checkCorrection(previous, previous.review(), actor);
        }
        ElectionSummary election = election(code, previous == null ? null : previous.electionId());
        guard.check(election.id(), ElectionOperation.REGISTER_PARTY);
        var prepared = uploads.prepare(documents, FileKind.LOGO, previous == null);
        if (queries.partyConflict(election.id(), id == null ? 0L : id, fields, actor.accountId())) {
            throw new DuplicateRequestException("Nombre, siglas o representante ya inscritos en esta elección.");
        }
        return uploads.submit(prepared, documents, batch -> {
            guard.lockAndCheck(election.id(), ElectionOperation.REGISTER_PARTY);
            Party locked = id == null ? null : parties.lock(id);
            if (locked != null) {
                checkCorrection(locked, locked.review(), actor);
            }
            Long logo = batch.persist(prepared.image(), locked == null ? null : locked.logoFileId());
            Long legal = batch.persist(prepared.legal(), locked == null ? null : locked.legalDocumentFileId());
            Party party = locked == null
                    ? Party.register(election.id(), fields.name(), fields.acronym(), fields.phone(),
                            actor.accountId(), actor.cui(), logo, legal, clock.instant())
                    : locked.correct(fields.name(), fields.acronym(), fields.phone(), logo, legal, clock.instant());
            Party saved = parties.save(party);
            reviews.append(RequestType.PARTY, saved.id(), party.review().pendingRecords());
            return new SubmissionResult(saved.id(), saved.review().status());
        });
    }

    public SubmissionResult candidate(String code, Long id, Actor actor, CandidateFields fields, Documents documents) {
        Candidacy previous = id == null ? null : candidates.getCandidate(id);
        ElectionSummary election = election(code, previous == null ? null : previous.electionId());
        Party party = previous == null ? parties.active(election.id(), actor.accountId())
                .orElseThrow(() -> new IneligibleException("Se requiere un partido aprobado."))
                : parties.get(previous.partyId());
        if (previous != null) {
            checkCorrection(party, previous.review(), actor);
        }
        guard.check(election.id(), ElectionOperation.REGISTER_CANDIDACY);
        party.requireApproval();
        var prepared = uploads.prepare(documents, FileKind.PHOTO, previous == null);
        if (queries.candidateConflict(election.id(), id == null ? 0L : id, fields, party.id())) {
            throw new DuplicateRequestException("El ciudadano o cargo ya tiene una candidatura activa.");
        }
        CitizenRecord citizen = registry.findByCui(fields.candidateCui())
                .orElseThrow(() -> new IneligibleException("El ciudadano no figura en el registro."));
        Candidacy.validate(party, fields.position(), fields.municipalityCode(), citizen.cui(),
                citizen.enabled(), citizen.birthDate(), election.startsAt());
        return uploads.submit(prepared, documents, batch -> {
            guard.lockAndCheck(election.id(), ElectionOperation.REGISTER_CANDIDACY);
            ElectionSummary current = election(null, election.id());
            if (fields.position() == Position.ALCALDIA
                    && !structure.municipalityHasCenters(election.id(), fields.municipalityCode())) {
                throw new IneligibleException("El municipio no tiene centros en esta elección.");
            }
            Candidacy locked = id == null ? null : candidates.lockCandidate(id);
            if (locked != null) {
                checkCorrection(party, locked.review(), actor);
            }
            Long photo = batch.persist(prepared.image(), locked == null ? null : locked.photoFileId());
            Long legal = batch.persist(prepared.legal(), locked == null ? null : locked.legalDocumentFileId());
            String names = citizen.firstNames() + " " + citizen.lastNames();
            Candidacy candidate = locked == null
                    ? Candidacy.register(party, fields.position(), fields.municipalityCode(), citizen.cui(), names,
                            citizen.birthDate(), citizen.enabled(), current.startsAt(), photo, legal, clock.instant())
                    : locked.correct(party, fields.position(), fields.municipalityCode(), citizen.cui(), names,
                            citizen.birthDate(), citizen.enabled(), current.startsAt(), photo, legal, clock.instant());
            Candidacy saved = candidates.save(candidate);
            reviews.append(RequestType.CANDIDACY, saved.id(), candidate.review().pendingRecords());
            return new SubmissionResult(saved.id(), saved.review().status());
        });
    }

    private ElectionSummary election(String code, Long id) {
        return (id == null ? elections.findByCode(code) : elections.findById(id))
                .orElseThrow(ElectionNotFoundException::new);
    }

    private void checkCorrection(Party party, ReviewProcess review, Actor actor) {
        if (!party.representativeAccountId().equals(actor.accountId())) {
            throw new ForbiddenException("Solo el representante puede corregir la solicitud.");
        }
        if (!review.isEditable()) {
            throw new InvalidReviewException();
        }
    }
}
