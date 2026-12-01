package ar.edu.um.turnos.reservas.reservation.application.service;

import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationNotFoundException;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cambios de estado que compiten con los eventos de Kafka. Es una clase aparte (como
 * CatalogChangeApplier en el catalogo) para que @Transactional pase por el proxy de Spring:
 * llamado desde otro metodo de la misma clase, no tendria efecto.
 */
@Service
@RequiredArgsConstructor
public class ReservationStateService {

    static final String CANCELLED_BY_USER = "CANCELLED_BY_USER";

    private final ReservationRepository reservationRepository;

    /**
     * Relee el proceso con la fila bloqueada: si mientras se publicaba el telefono llego la
     * confirmacion por Kafka, el estado ya es CONFIRMED y no se pisa con PHONE_SUBMITTED.
     */
    @Transactional
    public Reservation markPhoneSubmitted(String reservationProcessId, Instant now) {
        Reservation reservation = reservationRepository
            .findByReservationProcessIdForUpdate(reservationProcessId)
            .orElseThrow(() -> new ReservationNotFoundException(reservationProcessId));
        if (reservation.transitionTo(ReservationStatus.PHONE_SUBMITTED, null, now)) {
            return reservationRepository.save(reservation);
        }
        return reservation;
    }

    /** La cancelacion confirmada por la catedra se aplica con la fila bloqueada, como el telefono. */
    @Transactional
    public Reservation markCancelled(String reservationProcessId, Instant now) {
        Reservation reservation = reservationRepository
            .findByReservationProcessIdForUpdate(reservationProcessId)
            .orElseThrow(() -> new ReservationNotFoundException(reservationProcessId));
        if (reservation.transitionTo(ReservationStatus.CANCELLED, CANCELLED_BY_USER, now)) {
            return reservationRepository.save(reservation);
        }
        return reservation;
    }
}
