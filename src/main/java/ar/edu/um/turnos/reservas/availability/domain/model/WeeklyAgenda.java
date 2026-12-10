package ar.edu.um.turnos.reservas.availability.domain.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Arma la agenda de un profesional: los turnos que permite su horario semanal (catalogo), cada uno
 * marcado como libre u ocupado segun las ocupaciones de la catedra. Es logica pura: no consulta
 * nada, por eso vive en el dominio y la usan tanto la disponibilidad como la agenda completa.
 */
public final class WeeklyAgenda {

    private WeeklyAgenda() {}

    public static List<AgendaSlot> build(
        List<ScheduleBlock> schedule,
        List<Occupancy> occupancies,
        LocalDate from,
        LocalDate to,
        LocalDateTime now
    ) {
        Map<LocalDateTime, SlotStatus> occupied = new HashMap<>();
        for (Occupancy occupancy : occupancies) {
            // Si un turno aparece como HELD y como CONFIRMED, prevalece CONFIRMED (anexo, seccion 8).
            occupied.merge(occupancy.startDateTime(), SlotStatus.fromOccupancy(occupancy.getStatus()), WeeklyAgenda::stronger);
        }

        return from
            .datesUntil(to.plusDays(1))
            .flatMap(date -> schedule.stream().flatMap(block -> block.slotsOn(date).stream()))
            .filter(slot -> slot.startDateTime().isAfter(now))
            .map(slot ->
                AgendaSlot.builder()
                    .date(slot.getDate())
                    .startTime(slot.getStartTime())
                    .endTime(slot.getEndTime())
                    .status(occupied.getOrDefault(slot.startDateTime(), SlotStatus.AVAILABLE))
                    .build()
            )
            .sorted(Comparator.comparing(AgendaSlot::startDateTime))
            .toList();
    }

    private static SlotStatus stronger(SlotStatus first, SlotStatus second) {
        return first == SlotStatus.RESERVED || second == SlotStatus.RESERVED ? SlotStatus.RESERVED : first;
    }
}
