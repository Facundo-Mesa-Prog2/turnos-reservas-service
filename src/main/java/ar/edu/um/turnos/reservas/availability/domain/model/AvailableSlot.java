package ar.edu.um.turnos.reservas.availability.domain.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

/** Un turno que el usuario puede reservar. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class AvailableSlot {

    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;

    public LocalDateTime startDateTime() {
        return LocalDateTime.of(date, startTime);
    }
}
