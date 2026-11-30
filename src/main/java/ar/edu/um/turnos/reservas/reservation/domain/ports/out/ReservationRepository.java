package ar.edu.um.turnos.reservas.reservation.domain.ports.out;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import java.util.Optional;

public interface ReservationRepository {
    Reservation save(Reservation reservation);

    Optional<Reservation> findByReservationProcessId(String reservationProcessId);

    /**
     * Lee el proceso bloqueando su fila hasta el fin de la transaccion. Lo usan los que modifican
     * el estado (eventos de Kafka y envio del telefono) para no pisarse entre si.
     */
    Optional<Reservation> findByReservationProcessIdForUpdate(String reservationProcessId);
}
