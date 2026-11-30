package ar.edu.um.turnos.reservas.reservation.application.usecases;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationEvent;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.ApplyReservationEventUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ProcessedEventRepository;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Aplica un evento de la catedra al proceso local.
 * <p>
 * Todo ocurre en una transaccion: el cambio de estado y el registro del eventId se guardan juntos
 * o no se guarda nada. Si Kafka entrega el mismo evento otra vez, se reconoce y no se repite el efecto.
 */
@Component
@RequiredArgsConstructor
public class ApplyReservationEventUseCaseImpl implements ApplyReservationEventUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(ApplyReservationEventUseCaseImpl.class);

    private final ReservationRepository reservationRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final Clock clock;

    @Override
    @Transactional
    public void applyEvent(ReservationEvent event) {
        if (processedEventRepository.isProcessed(event.getEventId())) {
            LOG.info("Evento {} duplicado: ya fue procesado, se ignora", event.getEventId());
            return;
        }

        Instant now = clock.instant();
        Optional<Reservation> found = reservationRepository.findByReservationProcessIdForUpdate(event.getReservationProcessId());
        if (found.isEmpty()) {
            LOG.warn("Evento {} para un proceso desconocido ({}), se ignora", event.getEventId(), event.getReservationProcessId());
        } else {
            Reservation reservation = found.orElseThrow();
            apply(reservation, event, now);
            reservationRepository.save(reservation);
        }

        processedEventRepository.markProcessed(event.getEventId(), event.getRawEventType(), now);
    }

    private void apply(Reservation reservation, ReservationEvent event, Instant now) {
        boolean changed =
            switch (event.getType()) {
                case ADDITIONAL_INFORMATION_REQUESTED -> registerPhoneRequest(reservation, event, now);
                case APPOINTMENT_CONFIRMED -> confirm(reservation, event, now);
                case ADDITIONAL_INFORMATION_REJECTED -> reservation.transitionTo(ReservationStatus.PHONE_REJECTED, event.getReason(), now);
                case APPOINTMENT_PROCESS_EXPIRED -> reservation.transitionTo(ReservationStatus.EXPIRED, event.getReason(), now);
                case APPOINTMENT_PROCESS_INVALID -> reservation.transitionTo(ReservationStatus.INVALID, event.getReason(), now);
                case APPOINTMENT_CANCELLED -> reservation.transitionTo(ReservationStatus.CANCELLED, event.getReason(), now);
                case UNKNOWN -> false;
            };
        if (!changed) {
            // Evento tardio o que no aplica al estado actual: un estado final no se reabre (anexo 18.3).
            LOG.info(
                "Evento {} ({}) no modifica el proceso {} en estado {}",
                event.getEventId(),
                event.getRawEventType(),
                reservation.getReservationProcessId(),
                reservation.getStatus()
            );
        }
    }

    /** Se guarda el eventId para reenviarlo como requestEventId junto con el telefono (anexo 15.4). */
    private boolean registerPhoneRequest(Reservation reservation, ReservationEvent event, Instant now) {
        if (reservation.getStatus().isProcessFinished()) {
            return false;
        }
        reservation.registerPhoneRequest(event.getEventId(), now);
        // Si la respuesta 202 de la confirmacion se perdio, el proceso sigue en HELD: el evento lo hace avanzar.
        reservation.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, now);
        return true;
    }

    private boolean confirm(Reservation reservation, ReservationEvent event, Instant now) {
        boolean changed = reservation.transitionTo(ReservationStatus.CONFIRMED, null, now);
        if (changed) {
            reservation.registerCatedraReservationId(event.getCatedraReservationId(), now);
        }
        return changed;
    }
}
