package ar.edu.um.turnos.reservas.reservation.domain.ports.out;

import ar.edu.um.turnos.reservas.reservation.domain.model.PatientIdentity;
import java.time.Instant;
import java.util.Optional;

public interface PatientIdentityRepository {
    Optional<PatientIdentity> findByUserLogin(String userLogin);

    /**
     * Devuelve la identidad del usuario; si todavia no tiene, la crea.
     * Dos pedidos simultaneos del mismo usuario terminan con la misma identidad.
     */
    PatientIdentity getOrCreate(String userLogin, Instant now);
}
