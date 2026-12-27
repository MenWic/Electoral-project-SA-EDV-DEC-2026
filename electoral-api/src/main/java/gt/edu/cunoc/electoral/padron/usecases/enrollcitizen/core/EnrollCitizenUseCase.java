package gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.padron.core.SeatCopier;
import gt.edu.cunoc.electoral.padron.core.exception.AlreadyEnrolledException;
import gt.edu.cunoc.electoral.padron.core.exception.CitizenNotInRegistryException;
import gt.edu.cunoc.electoral.padron.core.exception.MunicipalityWithoutTablesException;
import gt.edu.cunoc.electoral.padron.core.exception.NoSeatsAvailableException;
import gt.edu.cunoc.electoral.padron.core.moduleapi.CitizenEnrolled;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentRepository;
import gt.edu.cunoc.electoral.padron.core.port.out.ITableSeatRepository;
import gt.edu.cunoc.electoral.padron.domain.Enrollment;
import gt.edu.cunoc.electoral.padron.domain.TableSeat;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// Caso de uso "empadronarse". RENAP se consulta antes de abrir la transacción (no retiene bloqueos ni conexión)
// Dentro: lugar en la mesa (UPDATE condicional) y empadronamiento se confirman juntos o ninguno
@Service
@Slf4j
public class EnrollCitizenUseCase {
    private final IElectionLookup elections;
    private final IElectionGuard guard;
    private final ICitizenRegistry registry;
    private final SeatCopier seatCopier;
    private final ITableSeatRepository seats;
    private final IEnrollmentRepository enrollments;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transactions;
    private final Clock clock;

    public EnrollCitizenUseCase(IElectionLookup elections, IElectionGuard guard, ICitizenRegistry registry,
            SeatCopier seatCopier, ITableSeatRepository seats, IEnrollmentRepository enrollments,
            ApplicationEventPublisher events, TransactionTemplate transactions, Clock clock) {
        this.elections = elections;
        this.guard = guard;
        this.registry = registry;
        this.seatCopier = seatCopier;
        this.seats = seats;
        this.enrollments = enrollments;
        this.events = events;
        this.transactions = transactions;
        this.clock = clock;
    }

    public EnrollCitizenResult execute(EnrollCitizenCommand command) {
        ElectionSummary election = elections.getByCode(command.electionCode());
        guard.check(election.id(), ElectionOperation.ENROLL);
        // Antes de gastar cuota de RENAP: un reintento recibe 409 de inmediato
        if (enrollments.existsFor(election.id(), command.citizenAccountId())) {
            throw new AlreadyEnrolledException();
        }
        CitizenRecord citizen = registry.findByCui(command.citizenCui())
                .orElseThrow(CitizenNotInRegistryException::new);
        Enrollment enrollment = Enrollment.request(election.id(), command.citizenAccountId(), citizen.cui(),
                citizen.municipalityCode(), citizen.enabled(), citizen.birthDate(), election.startsAt(),
                clock.instant());

        TableSeat seat = transactions.execute(status -> {
            guard.lockAndCheck(election.id(), ElectionOperation.ENROLL);
            seatCopier.ensureCopied(election.id());
            TableSeat taken = takeSeat(election.id(), enrollment.getMunicipalityCode());
            enrollment.assignTo(taken);
            enrollments.save(enrollment);
            events.publishEvent(new CitizenEnrolled(election.id(), command.citizenAccountId(), taken.centerName(),
                    taken.centerAddress(), taken.tableCode(), taken.municipalityCode()));
            return taken;
        });
        log.info("Empadronamiento registrado en la elección {}, mesa {}", election.code(), seat.tableCode());
        return new EnrollCitizenResult(election.code(), seat.municipalityCode(), seat.centerCode(), seat.centerName(),
                seat.centerAddress(), seat.tableCode());
    }

    // Prueba las mesas en orden de asignación; la primera que acepte el UPDATE condicional gana
    private TableSeat takeSeat(Long electionId, String municipalityCode) {
        if (!seats.existsIn(electionId, municipalityCode)) {
            throw new MunicipalityWithoutTablesException();
        }
        for (TableSeat candidate : seats.withRoomIn(electionId, municipalityCode)) {
            if (seats.occupy(candidate.id())) {
                return candidate;
            }
        }
        throw new NoSeatsAvailableException();
    }
}
