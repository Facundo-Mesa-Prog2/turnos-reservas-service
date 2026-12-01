package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Un elemento de GET /api/appointments. Solo se leen los campos que necesita la recuperacion;
 * el resto (nombre y telefono del paciente, etc.) se ignora y no se guarda.
 */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AppointmentSummary {

    private Long reservationId;
    private String reservationProcessId;
    private String externalPatientId;
    private String status;
}
