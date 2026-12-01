package ar.edu.um.turnos.reservas.reservation.application.usecases;

import ar.edu.um.turnos.reservas.reservation.application.exception.CancellationTooLateException;
import ar.edu.um.turnos.reservas.reservation.application.exception.CatedraRejectedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationAccessDeniedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationNotCancellableException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationNotFoundException;
import ar.edu.um.turnos.reservas.reservation.application.service.ReservationStateService;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.CancelReservationUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.AppointmentCancellationPort;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** CU-11: cancelacion sincronica contra la catedra, con anticipacion minima configurable. */
@Component
public class CancelReservationUseCaseImpl implements CancelReservationUseCase {

    static final String CANCELLATION_REASON = "Cancelada por el usuario";

    private final ReservationRepository reservationRepository;
    private final AppointmentCancellationPort cancellationPort;
    private final ReservationStateService reservationStateService;
    private final Clock clock;
    private final Duration minimumAdvance;

    public CancelReservationUseCaseImpl(
        ReservationRepository reservationRepository,
        AppointmentCancellationPort cancellationPort,
        ReservationStateService reservationStateService,
        Clock clock,
        @Value("${reservas.cancellation.min-advance:40m}") Duration minimumAdvance
    ) {
        this.reservationRepository = reservationRepository;
        this.cancellationPort = cancellationPort;
        this.reservationStateService = reservationStateService;
        this.clock = clock;
        this.minimumAdvance = minimumAdvance;
    }

    @Override
    public Reservation cancelReservation(String reservationProcessId, String userLogin) {
        Reservation reservation = reservationRepository
            .findByReservationProcessId(reservationProcessId)
            .orElseThrow(() -> new ReservationNotFoundException(reservationProcessId));
        if (!reservation.belongsTo(userLogin)) {
            throw new ReservationAccessDeniedException();
        }
        // Idempotente, igual que en la catedra: cancelar algo ya cancelado devuelve su estado sin error.
        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            return reservation;
        }
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new ReservationNotCancellableException(
                "Solo se puede cancelar una reserva confirmada; esta esta en " + reservation.getStatus() + "."
            );
        }
        Instant now = clock.instant();
        ensureEnoughAdvance(reservation, now);

        try {
            cancellationPort.cancel(reservationProcessId, CANCELLATION_REASON);
        } catch (CatedraRejectedException rejected) {
            throw new ReservationNotCancellableException("La catedra no permite cancelar esta reserva (" + rejected.getCode() + ").");
        }
        // La catedra respondio CANCELLED: se refleja ya, sin esperar el evento AppointmentCancelled.
        // Cuando ese evento llegue, la transicion repetida se ignora.
        return reservationStateService.markCancelled(reservationProcessId, now);
    }

    /** El turno se interpreta en la hora local de atencion (la zona del Clock del sistema). */
    private void ensureEnoughAdvance(Reservation reservation, Instant now) {
        Instant appointmentStart = LocalDateTime.of(reservation.getDate(), reservation.getStartTime()).atZone(clock.getZone()).toInstant();
        if (Duration.between(now, appointmentStart).compareTo(minimumAdvance) < 0) {
            throw new CancellationTooLateException(minimumAdvance);
        }
    }
}
