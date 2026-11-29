package ar.edu.um.turnos.reservas.availability.infrastructure.catedra.mapper;

import ar.edu.um.turnos.reservas.availability.domain.model.Occupancy;
import ar.edu.um.turnos.reservas.availability.infrastructure.catedra.dto.OccupanciesResponse;
import org.springframework.stereotype.Component;

@Component
public class CatedraOccupancyMapper {

    public Occupancy toDomain(OccupanciesResponse.OccupancyDto dto) {
        return Occupancy.builder().date(dto.getDate()).startTime(dto.getStartTime()).status(dto.getStatus()).build();
    }
}
