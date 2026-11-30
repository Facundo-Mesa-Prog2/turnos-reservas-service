package ar.edu.um.turnos.reservas.reservation.application.usecases;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.availability.application.exception.ProfessionalNotFoundException;
import ar.edu.um.turnos.reservas.availability.domain.ports.in.GetAvailabilityUseCase;
import ar.edu.um.turnos.reservas.reservation.application.exception.CatedraRejectedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationRejectedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.SlotNotAvailableException;
import ar.edu.um.turnos.reservas.reservation.domain.model.HoldGrant;
import ar.edu.um.turnos.reservas.reservation.domain.model.PatientIdentity;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.model.StartReservationCommand;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.StartReservationUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.AppointmentHoldPort;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.PatientIdentityRepository;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * CU-8, primera parte: hold y confirmacion inicial.
 * El resto del flujo (telefono y resultado) llega despues por Kafka.
 */
@Component
@RequiredArgsConstructor
public class StartReservationUseCaseImpl implements StartReservationUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(StartReservationUseCaseImpl.class);

    private static final Set<String> SLOT_TAKEN = Set.of("SLOT_ALREADY_HELD", "SLOT_ALREADY_RESERVED");
    private static final Set<String> HOLD_GONE = Set.of("HOLD_EXPIRED", "HOLD_NOT_FOUND");

    private final GetAvailabilityUseCase getAvailabilityUseCase;
    private final PatientIdentityRepository patientIdentityRepository;
    private final AppointmentHoldPort holdPort;
    private final ReservationRepository reservationRepository;
    private final Clock clock;

    @Override
    public Reservation startReservation(StartReservationCommand command) {
        ensureSlotIsAvailable(command);

        Instant now = clock.instant();
        PatientIdentity identity = patientIdentityRepository.getOrCreate(command.getUserLogin(), now);

        HoldGrant hold = createHold(command, identity.getExternalPatientId());

        // Se guarda apenas existe el hold: desde aca el proceso ya existe en la catedra
        // y tiene que poder reconstruirse aunque el servicio se reinicie.
        Reservation reservation = reservationRepository.save(
            Reservation.fromHold(
                hold.getReservationProcessId(),
                hold.getHoldId(),
                command.getUserLogin(),
                identity.getExternalPatientId(),
                command.getProfessionalId(),
                command.getDate(),
                command.getStartTime(),
                hold.getExpiresAt(),
                now
            )
        );

        return confirmHold(reservation, command);
    }

    /** Enunciado 4.2: antes de iniciar una operacion se consulta la informacion vigente del catalogo. */
    private void ensureSlotIsAvailable(StartReservationCommand command) {
        boolean available = getAvailabilityUseCase
            .getAvailability(command.getProfessionalId(), command.getDate(), command.getDate())
            .stream()
            .anyMatch(slot -> slot.getStartTime().equals(command.getStartTime()));
        if (!available) {
            throw new SlotNotAvailableException();
        }
    }

    private HoldGrant createHold(StartReservationCommand command, String externalPatientId) {
        try {
            return holdPort.createHold(command.getProfessionalId(), command.getDate(), command.getStartTime(), externalPatientId);
        } catch (CatedraRejectedException rejected) {
            if (SLOT_TAKEN.contains(rejected.getCode())) {
                throw new SlotNotAvailableException();
            }
            if ("PROFESSIONAL_NOT_FOUND".equals(rejected.getCode())) {
                throw new ProfessionalNotFoundException(command.getProfessionalId());
            }
            throw new ReservationRejectedException(rejected.getCode());
        }
    }

    private Reservation confirmHold(Reservation reservation, StartReservationCommand command) {
        try {
            holdPort.confirmHold(
                reservation.getHoldId(),
                reservation.getExternalPatientId(),
                command.getPatientFirstName(),
                command.getPatientLastName()
            );
            reservation.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, clock.instant());
        } catch (CatedraRejectedException rejected) {
            if ("RESERVATION_PROCESS_ALREADY_CONFIRMED".equals(rejected.getCode())) {
                // La confirmacion ya se habia aplicado (por ejemplo, un reintento): mismo resultado.
                reservation.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, clock.instant());
            } else if (HOLD_GONE.contains(rejected.getCode())) {
                reservation.transitionTo(ReservationStatus.EXPIRED, rejected.getCode(), clock.instant());
            } else {
                reservation.transitionTo(ReservationStatus.INVALID, rejected.getCode(), clock.instant());
            }
        } catch (ExternalServiceUnavailableException unavailable) {
            // Un timeout no prueba que la confirmacion haya fallado (anexo 18.4): el proceso queda HELD
            // y lo resuelven los eventos de Kafka o la reconciliacion. No se reintenta a ciegas.
            LOG.warn("Confirmacion del hold {} sin respuesta; queda HELD", reservation.getHoldId());
        }
        return reservationRepository.save(reservation);
    }
}
