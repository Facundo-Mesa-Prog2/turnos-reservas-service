package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/** POST /api/appointment-holds (anexo, seccion 9). La hora viaja como "HH:mm". */
@Getter
@Builder
@AllArgsConstructor
public class HoldRequest {

    private Long professionalId;
    private LocalDate date;
    private String startTime;
    private String externalPatientId;
}
