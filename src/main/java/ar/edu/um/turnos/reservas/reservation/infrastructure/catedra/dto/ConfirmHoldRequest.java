package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/** POST /api/appointment-holds/{holdId}/confirm (anexo, seccion 10). */
@Getter
@Builder
@AllArgsConstructor
public class ConfirmHoldRequest {

    private String externalPatientId;
    private String patientFirstName;
    private String patientLastName;
}
