package ar.edu.um.turnos.reservas.reservation.domain.ports.in;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;

public interface CancelReservationUseCase {
    Reservation cancelReservation(String reservationProcessId, String userLogin);
}
