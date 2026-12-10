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

/** Un turno de la agenda de un profesional, libre u ocupado. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class AgendaSlot {

    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private SlotStatus status;

    public LocalDateTime startDateTime() {
        return LocalDateTime.of(date, startTime);
    }

    public boolean isAvailable() {
        return status == SlotStatus.AVAILABLE;
    }
}
