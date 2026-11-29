package ar.edu.um.turnos.reservas.reservation.domain.model;

import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Identificador con el que la catedra conoce a un usuario (externalPatientId).
 * <p>
 * Es aleatorio a proposito: no envia datos personales al exterior, no cambia si el usuario
 * cambia otros datos y no permite deducir cuantos usuarios tiene el sistema.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientIdentity {

    private String userLogin;
    private String externalPatientId;
    private Instant createdAt;

    public static PatientIdentity newFor(String userLogin, Instant now) {
        return PatientIdentity.builder().userLogin(userLogin).externalPatientId(UUID.randomUUID().toString()).createdAt(now).build();
    }
}
