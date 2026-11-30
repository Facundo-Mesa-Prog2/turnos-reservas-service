package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository;

import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.entity.ReservationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaReservationRepository extends JpaRepository<ReservationEntity, String> {}
