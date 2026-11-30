package ar.edu.um.turnos.reservas.reservation.domain.ports.in;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;

public interface SubmitPhoneUseCase {
    Reservation submitPhone(String reservationProcessId, String userLogin, String rawPhoneNumber);
}
