package ar.edu.um.turnos.reservas.reservation.domain.ports.in;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageRequest;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageResult;

public interface ListMyReservationsUseCase {
    PageResult<Reservation> listMyReservations(String userLogin, PageRequest pageRequest);
}
