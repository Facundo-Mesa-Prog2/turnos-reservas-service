package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository;

import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.entity.ReservationEntity;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JpaReservationRepository extends JpaRepository<ReservationEntity, String> {
    /** SELECT ... FOR UPDATE: otra transaccion que quiera la misma fila espera a que esta termine. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReservationEntity r where r.reservationProcessId = :id")
    Optional<ReservationEntity> findByIdForUpdate(@Param("id") String reservationProcessId);

    Page<ReservationEntity> findByUserLogin(String userLogin, Pageable pageable);

    List<ReservationEntity> findByStatusIn(Collection<ReservationStatus> statuses);
}
