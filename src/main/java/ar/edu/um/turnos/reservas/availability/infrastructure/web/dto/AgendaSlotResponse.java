package ar.edu.um.turnos.reservas.availability.infrastructure.web.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgendaSlotResponse {

    private LocalDate date;
    private String startTime;
    private String endTime;

    /** AVAILABLE, HELD (bloqueado por otro, puede liberarse) o RESERVED. */
    private String status;
}
