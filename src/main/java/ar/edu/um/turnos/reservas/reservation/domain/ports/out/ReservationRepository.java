package ar.edu.um.turnos.reservas.reservation.domain.ports.out;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import java.util.Optional;

public interface ReservationRepository {
    Reservation save(Reservation reservation);

    Optional<Reservation> findByReservationProcessId(String reservationProcessId);
}
