package ar.edu.um.turnos.reservas.availability.infrastructure.catalogo.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Respuesta de GET /api/professionals/{id}/schedule del servicio de catalogo. */
@Getter
@Setter
@NoArgsConstructor
public class WeeklyScheduleDto {

    private Long id;
    private Long professionalId;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer slotDurationMinutes;
}
