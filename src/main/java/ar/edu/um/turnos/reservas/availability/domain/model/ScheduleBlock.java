package ar.edu.um.turnos.reservas.availability.domain.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Un bloque de la agenda semanal de un profesional, tal como lo informa el catalogo. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleBlock {

    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private int slotDurationMinutes;

    /**
     * Genera los slots de este bloque para una fecha. Un slot que no entra completo antes
     * del fin del bloque se descarta. Se calcula en minutos del dia para no dar la vuelta
     * a medianoche (LocalTime.plusMinutes volveria a las 00:00).
     */
    public List<AvailableSlot> slotsOn(LocalDate date) {
        if (date.getDayOfWeek() != dayOfWeek || slotDurationMinutes <= 0) {
            return List.of();
        }
        int end = endTime.toSecondOfDay() / 60;
        List<AvailableSlot> slots = new ArrayList<>();
        for (int start = startTime.toSecondOfDay() / 60; start + slotDurationMinutes <= end; start += slotDurationMinutes) {
            slots.add(
                AvailableSlot.builder()
                    .date(date)
                    .startTime(LocalTime.ofSecondOfDay(start * 60L))
                    .endTime(LocalTime.ofSecondOfDay((start + slotDurationMinutes) * 60L))
                    .build()
            );
        }
        return slots;
    }
}
