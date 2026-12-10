package ar.edu.um.turnos.reservas.availability.infrastructure.web.mapper;

import ar.edu.um.turnos.reservas.availability.domain.model.AgendaSlot;
import ar.edu.um.turnos.reservas.availability.domain.model.AvailableSlot;
import ar.edu.um.turnos.reservas.availability.infrastructure.web.dto.AgendaSlotResponse;
import ar.edu.um.turnos.reservas.availability.infrastructure.web.dto.AvailableSlotResponse;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class AvailableSlotDtoMapper {

    private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    public AvailableSlotResponse toResponse(AvailableSlot slot) {
        return AvailableSlotResponse.builder()
            .date(slot.getDate())
            .startTime(slot.getStartTime().format(HOUR_MINUTE))
            .endTime(slot.getEndTime().format(HOUR_MINUTE))
            .build();
    }

    public AgendaSlotResponse toResponse(AgendaSlot slot) {
        return AgendaSlotResponse.builder()
            .date(slot.getDate())
            .startTime(slot.getStartTime().format(HOUR_MINUTE))
            .endTime(slot.getEndTime().format(HOUR_MINUTE))
            .status(slot.getStatus().name())
            .build();
    }
}
