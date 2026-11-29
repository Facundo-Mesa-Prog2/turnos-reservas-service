package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository;

import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.entity.PatientIdentityEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaPatientIdentityRepository extends JpaRepository<PatientIdentityEntity, String> {}
