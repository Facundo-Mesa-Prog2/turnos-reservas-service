package ar.edu.um.turnos.reservas.reservation.domain.ports.in;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.StartReservationCommand;

public interface StartReservationUseCase {
    Reservation startReservation(StartReservationCommand command);
}
