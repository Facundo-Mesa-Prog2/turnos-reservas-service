package ar.edu.um.turnos.reservas.reservation.domain.ports.out;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageRequest;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageResult;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository {
    Reservation save(Reservation reservation);

    Optional<Reservation> findByReservationProcessId(String reservationProcessId);

    /**
     * Lee el proceso bloqueando su fila hasta el fin de la transaccion. Lo usan los que modifican
     * el estado (eventos de Kafka y envio del telefono) para no pisarse entre si.
     */
    Optional<Reservation> findByReservationProcessIdForUpdate(String reservationProcessId);

    /** Reservas de un usuario, la mas proxima primero. Es la consulta que garantiza el aislamiento (CU-10). */
    PageResult<Reservation> findByUserLogin(String userLogin, PageRequest pageRequest);

    /** Procesos que todavia esperan algo de la catedra: los candidatos a recuperar. */
    List<Reservation> findUnfinished();
}
