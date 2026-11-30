package ar.edu.um.turnos.reservas.reservation.domain.ports.in;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;

public interface GetReservationUseCase {
    Reservation getReservation(String reservationProcessId, String userLogin);
}
