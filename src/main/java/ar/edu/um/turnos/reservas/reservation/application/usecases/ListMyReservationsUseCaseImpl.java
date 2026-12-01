package ar.edu.um.turnos.reservas.reservation.application.usecases;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageRequest;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageResult;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.ListMyReservationsUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * CU-10: se lee de la base local, no de la catedra. La base esta al dia por los eventos de Kafka,
 * responde aunque la catedra este caida, y es la unica fuente que sabe que reserva es de quien.
 */
@Component
@RequiredArgsConstructor
public class ListMyReservationsUseCaseImpl implements ListMyReservationsUseCase {

    private final ReservationRepository reservationRepository;

    @Override
    public PageResult<Reservation> listMyReservations(String userLogin, PageRequest pageRequest) {
        return reservationRepository.findByUserLogin(userLogin, pageRequest);
    }
}
