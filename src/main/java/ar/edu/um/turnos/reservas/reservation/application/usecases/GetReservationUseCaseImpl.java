package ar.edu.um.turnos.reservas.reservation.application.usecases;

import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationAccessDeniedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationNotFoundException;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.GetReservationUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** CU-9: lee el estado local, que mantienen al dia los eventos de Kafka. No consulta a la catedra. */
@Component
@RequiredArgsConstructor
public class GetReservationUseCaseImpl implements GetReservationUseCase {

    private final ReservationRepository reservationRepository;

    @Override
    public Reservation getReservation(String reservationProcessId, String userLogin) {
        Reservation reservation = reservationRepository
            .findByReservationProcessId(reservationProcessId)
            .orElseThrow(() -> new ReservationNotFoundException(reservationProcessId));
        if (!reservation.belongsTo(userLogin)) {
            throw new ReservationAccessDeniedException();
        }
        return reservation;
    }
}
