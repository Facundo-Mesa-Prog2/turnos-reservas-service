package ar.edu.um.turnos.reservas.availability.infrastructure.catalogo.mapper;

import ar.edu.um.turnos.reservas.availability.domain.model.ScheduleBlock;
import ar.edu.um.turnos.reservas.availability.infrastructure.catalogo.dto.WeeklyScheduleDto;
import org.springframework.stereotype.Component;

@Component
public class CatalogoScheduleMapper {

    public ScheduleBlock toDomain(WeeklyScheduleDto dto) {
        return ScheduleBlock.builder()
            .dayOfWeek(dto.getDayOfWeek())
            .startTime(dto.getStartTime())
            .endTime(dto.getEndTime())
            .slotDurationMinutes(dto.getSlotDurationMinutes() == null ? 0 : dto.getSlotDurationMinutes())
            .build();
    }
}
