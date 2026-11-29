package ar.edu.um.turnos.reservas.availability.infrastructure.web.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Horas como "HH:mm": el mismo formato que pide la catedra al crear el hold. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AvailableSlotResponse {

    private LocalDate date;
    private String startTime;
    private String endTime;
}
