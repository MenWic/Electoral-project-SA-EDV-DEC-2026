package gt.edu.cunoc.electoral.partidos.usecases.correctcandidacy.core;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IVotingStructureLookup;
import gt.edu.cunoc.electoral.partidos.core.RequestFiles;
import gt.edu.cunoc.electoral.partidos.core.RequestFiles.NewFile;
import gt.edu.cunoc.electoral.partidos.core.exception.DuplicateRequestException;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueryRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.RequestStatus;
import gt.edu.cunoc.electoral.partidos.domain.Candidacy;
import gt.edu.cunoc.electoral.partidos.domain.Candidate;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.IneligibleException;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import gt.edu.cunoc.electoral.shared.values.Cui;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import java.time.Clock;
import java.util.Arrays;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

// Caso de uso "corregir candidatura": solo el representante y solo si está OBSERVADA; vuelve a PENDIENTE
@Service
@Slf4j
public class CorrectCandidacyUseCase {
    private final IElectionLookup elections;
    private final IElectionGuard guard;
    private final IVotingStructureLookup structure;
    private final ICitizenRegistry registry;
    private final IPartyRepository parties;
    private final ICandidacyRepository candidacies;
    private final IRequestQueryRepository queries;
    private final IReviewRecordRepository reviews;
    private final RequestFiles files;
    private final Clock clock;

    public CorrectCandidacyUseCase(IElectionLookup elections, IElectionGuard guard, IVotingStructureLookup structure,
            ICitizenRegistry registry, IPartyRepository parties, ICandidacyRepository candidacies,
            IRequestQueryRepository queries, IReviewRecordRepository reviews, RequestFiles files, Clock clock) {
        this.elections = elections;
        this.guard = guard;
        this.structure = structure;
        this.registry = registry;
        this.parties = parties;
        this.candidacies = candidacies;
        this.queries = queries;
        this.reviews = reviews;
        this.files = files;
        this.clock = clock;
    }

    public RequestStatus execute(CorrectCandidacyCommand command) {
        Candidacy current = candidacies.get(command.candidacyId());
        Party party = parties.get(current.partyId());
        party.requireRepresentative(command.representative().accountId());
        current.review().requireEditable();
        ElectionSummary election = elections.getById(current.electionId());
        guard.check(election.id(), ElectionOperation.REGISTER_CANDIDACY);
        NewFile photo = files.prepare(FileKind.PHOTO, command.photo());
        NewFile legalDocument = files.prepare(FileKind.LEGAL_DOCUMENT, command.legalDocument());
        // Evita consultar RENAP y subir archivos en vano; si dos llegan a la vez, decide la restricción de la base
        if (queries.isCandidacyTaken(election.id(), current.id(), command.candidateCui(), command.position(),
                command.municipalityCode(), party.id())) {
            throw new DuplicateRequestException("El ciudadano o el cargo ya tiene una candidatura activa.");
        }
        Candidate candidate = findCandidate(command.candidateCui());
        var municipality = MunicipalityCode.ofNullable(command.municipalityCode());
        Candidacy.validate(party, command.position(), municipality, candidate, election.startsAt());

        Candidacy saved = files.uploadThenSave(Arrays.asList(photo, legalDocument), uploaded -> {
            guard.lockAndCheck(election.id(), ElectionOperation.REGISTER_CANDIDACY);
            requireCentersForMayor(election.id(), command.position(), command.municipalityCode());
            // La fecha de la elección pudo cambiar mientras se subían los archivos, y con ella la edad requerida
            ElectionSummary refreshed = elections.getById(election.id());
            Candidacy locked = candidacies.lock(current.id());
            Candidacy corrected = locked.correct(party, command.position(), municipality, candidate,
                    refreshed.startsAt(), uploaded.replace(photo, locked.photoFileId()),
                    uploaded.replace(legalDocument, locked.legalDocumentFileId()), clock.instant());
            Candidacy stored = candidacies.save(corrected);
            reviews.append(RequestType.CANDIDACY, stored.id(), corrected.review().pendingRecords());
            return stored;
        });
        log.info("Candidatura {} corregida y enviada otra vez a revisión", saved.id());
        return new RequestStatus(saved.id(), saved.review().status());
    }

    private Candidate findCandidate(String cui) {
        CitizenRecord citizen = registry.findByCui(cui)
                .orElseThrow(() -> new IneligibleException("El ciudadano no figura en el registro."));
        return new Candidate(new Cui(citizen.cui()), citizen.firstNames() + " " + citizen.lastNames(),
                citizen.birthDate(), citizen.enabled());
    }

    private void requireCentersForMayor(Long electionId, Position position, String municipalityCode) {
        if (position == Position.ALCALDIA && !structure.municipalityHasCenters(electionId, municipalityCode)) {
            throw new IneligibleException("El municipio no tiene centros en esta elección.");
        }
    }
}
