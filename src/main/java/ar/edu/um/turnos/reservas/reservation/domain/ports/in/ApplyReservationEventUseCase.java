package ar.edu.um.turnos.reservas.reservation.domain.ports.in;

import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationEvent;

public interface ApplyReservationEventUseCase {
    void applyEvent(ReservationEvent event);
}
