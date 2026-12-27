package gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.RegistryUnavailableException;
import gt.edu.cunoc.electoral.configuration.EnrollmentProperties;
import gt.edu.cunoc.electoral.padron.core.SagaProgress;
import gt.edu.cunoc.electoral.padron.core.SeatCompensation;
import gt.edu.cunoc.electoral.padron.core.event.CitizenEnrolled;
import gt.edu.cunoc.electoral.padron.core.exception.AlreadyEnrolledException;
import gt.edu.cunoc.electoral.padron.core.exception.CitizenNotInRegistryException;
import gt.edu.cunoc.electoral.padron.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.padron.core.exception.NoSeatsAvailableException;
import gt.edu.cunoc.electoral.padron.core.exception.SeatNotReservedException;
import gt.edu.cunoc.electoral.padron.core.exception.UncertainSeatReservationException;
import gt.edu.cunoc.electoral.padron.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentRepository;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentSagaRepository;
import gt.edu.cunoc.electoral.padron.core.port.out.ISeatReservations;
import gt.edu.cunoc.electoral.padron.domain.AssignedTable;
import gt.edu.cunoc.electoral.padron.domain.ElectionCopy;
import gt.edu.cunoc.electoral.padron.domain.Enrollment;
import gt.edu.cunoc.electoral.padron.domain.EnrollmentClosedException;
import gt.edu.cunoc.electoral.padron.domain.EnrollmentRequestExpiredException;
import gt.edu.cunoc.electoral.padron.domain.EnrollmentSaga;
import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;
import gt.edu.cunoc.electoral.shared.errors.OperationNotCompletedException;
import gt.edu.cunoc.electoral.shared.errors.OperationPendingException;
import gt.edu.cunoc.electoral.shared.values.Cui;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import java.time.Clock;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// Caso de uso "empadronarse", orquestado como SAGA: verificar en RENAP, reservar el lugar en electoral-api y registrar
// el padrón. Cada avance se guarda antes de seguir y ninguna llamada a otro sistema ocurre dentro de una transacción
@Service
@Slf4j
public class EnrollCitizenUseCase {
    private final IElectionCopyRepository elections;
    private final IEnrollmentRepository enrollments;
    private final IEnrollmentSagaRepository sagas;
    private final ICitizenRegistry registry;
    private final ISeatReservations seats;
    private final SagaProgress progress;
    private final SeatCompensation compensation;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transactions;
    private final EnrollmentProperties limits;
    private final Clock clock;

    public EnrollCitizenUseCase(IElectionCopyRepository elections, IEnrollmentRepository enrollments,
            IEnrollmentSagaRepository sagas, ICitizenRegistry registry, ISeatReservations seats,
            SagaProgress progress, SeatCompensation compensation, ApplicationEventPublisher events,
            TransactionTemplate transactions, EnrollmentProperties limits, Clock clock) {
        this.elections = elections;
        this.enrollments = enrollments;
        this.sagas = sagas;
        this.registry = registry;
        this.seats = seats;
        this.progress = progress;
        this.compensation = compensation;
        this.events = events;
        this.transactions = transactions;
        this.limits = limits;
        this.clock = clock;
    }

    public EnrollCitizenResult execute(EnrollCitizenCommand command) {
        ElectionCopy election = elections.findByCode(command.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        election.requireEnrollmentOpen(clock.instant());
        if (enrollments.existsFor(election.electionId(), command.citizenAccountId())) {
            throw new AlreadyEnrolledException();
        }
        var saga = EnrollmentSaga.start(UUID.randomUUID(), election.electionId(), command.citizenAccountId(),
                clock.instant(), limits.timeLimit());
        sagas.save(saga);

        Enrollment enrollment = verifyCitizen(saga, election, command);
        enrollment.assignTo(reserveSeat(saga, enrollment));
        register(saga, enrollment);

        log.info("SAGA {} COMPLETADA en la elección {}", saga.getId(), election.code());
        return EnrollCitizenResult.of(election.code(), enrollment.getAssignedTable());
    }

    private Enrollment verifyCitizen(EnrollmentSaga saga, ElectionCopy election, EnrollCitizenCommand command) {
        try {
            CitizenRecord citizen = registry.findByCui(command.citizenCui())
                    .orElseThrow(CitizenNotInRegistryException::new);
            var enrollment = Enrollment.request(election.electionId(), command.citizenAccountId(),
                    new Cui(citizen.cui()), new MunicipalityCode(citizen.municipalityCode()), citizen.enabled(),
                    citizen.birthDate(), election.startsAt(), clock.instant());
            progress.record(saga.getId(), current -> current.verifyCitizen(clock.instant()));
            return enrollment;
        } catch (BusinessRuleException notEligible) {
            fail(saga, notEligible.getMessage());
            throw notEligible;
        } catch (RegistryUnavailableException unavailable) {
            fail(saga, unavailable.getMessage());
            throw new OperationNotCompletedException(saga.getId(), unavailable.getMessage());
        }
    }

    private AssignedTable reserveSeat(EnrollmentSaga saga, Enrollment enrollment) {
        // Sin tiempo para la respuesta no se pide el lugar: quedaría reservado para una solicitud vencida
        if (!saga.hasTimeFor(limits.seatCallLimit(), clock.instant())) {
            var noTime = new SeatNotReservedException();
            fail(saga, noTime.getMessage());
            throw new OperationNotCompletedException(saga.getId(), noTime.getMessage());
        }
        progress.record(saga.getId(), current -> current.requestSeat(clock.instant()));
        try {
            AssignedTable table = seats.reserve(saga.getId(), enrollment.getElectionId(),
                    enrollment.getMunicipalityCode().value());
            progress.record(saga.getId(), current -> current.reserveSeat(clock.instant()));
            return table;
        } catch (NoSeatsAvailableException | EnrollmentClosedException rejected) {
            fail(saga, rejected.getMessage());
            throw rejected;
        } catch (SeatNotReservedException notReserved) {
            fail(saga, notReserved.getMessage());
            throw new OperationNotCompletedException(saga.getId(), notReserved.getMessage());
        } catch (UncertainSeatReservationException uncertain) {
            // Quien no respondió ahora difícilmente libere a tiempo: lo hace la recuperación y aquí se informa el id
            startCompensation(saga, uncertain.getMessage());
            throw pending(saga);
        }
    }

    // Padrón, COMPLETADA y evento se confirman juntos o ninguno
    private void register(EnrollmentSaga saga, Enrollment enrollment) {
        try {
            transactions.executeWithoutResult(status -> {
                progress.record(saga.getId(), current -> current.complete(clock.instant()));
                enrollments.save(enrollment);
                events.publishEvent(toEvent(enrollment));
            });
        } catch (EnrollmentRequestExpiredException takenByRecovery) {
            throw takenByRecovery;
        } catch (RuntimeException failure) {
            log.warn("SAGA {}: falló el registro en el padrón ({})", saga.getId(),
                    failure.getClass().getSimpleName());
            String reason = "No se pudo registrar el empadronamiento en el padrón.";
            startCompensation(saga, reason);
            if (saga.hasTimeFor(limits.seatCallLimit(), clock.instant())
                    && compensation.releaseSeatOf(saga.getId())) {
                throw new OperationNotCompletedException(saga.getId(), reason + " El lugar reservado se liberó.");
            }
            throw pending(saga);
        }
    }

    private void fail(EnrollmentSaga saga, String reason) {
        progress.record(saga.getId(), current -> current.fail(reason));
        log.info("SAGA {} FALLIDA: {}", saga.getId(), reason);
    }

    private void startCompensation(EnrollmentSaga saga, String reason) {
        progress.record(saga.getId(), current -> current.startCompensation(reason));
        log.info("SAGA {} COMPENSANDO: {}", saga.getId(), reason);
    }

    private static OperationPendingException pending(EnrollmentSaga saga) {
        return new OperationPendingException(saga.getId(),
                "El empadronamiento no se completó y se está deshaciendo. Consulte el estado de la solicitud.");
    }

    private static CitizenEnrolled toEvent(Enrollment enrollment) {
        AssignedTable table = enrollment.getAssignedTable();
        return new CitizenEnrolled(enrollment.getElectionId(), enrollment.getCitizenAccountId(), table.tableId(),
                table.centerName(), table.centerAddress(), table.tableCode(), table.municipalityCode().value());
    }
}
