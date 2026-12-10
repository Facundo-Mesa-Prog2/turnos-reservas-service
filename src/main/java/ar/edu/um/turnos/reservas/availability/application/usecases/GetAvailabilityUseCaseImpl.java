package ar.edu.um.turnos.reservas.availability.application.usecases;

import ar.edu.um.turnos.reservas.availability.application.exception.ProfessionalNotFoundException;
import ar.edu.um.turnos.reservas.availability.domain.model.AgendaSlot;
import ar.edu.um.turnos.reservas.availability.domain.model.AvailableSlot;
import ar.edu.um.turnos.reservas.availability.domain.model.Occupancy;
import ar.edu.um.turnos.reservas.availability.domain.model.ScheduleBlock;
import ar.edu.um.turnos.reservas.availability.domain.model.WeeklyAgenda;
import ar.edu.um.turnos.reservas.availability.domain.ports.in.GetAvailabilityUseCase;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.AppointmentOccupancyPort;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.ProfessionalSchedulePort;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GetAvailabilityUseCaseImpl implements GetAvailabilityUseCase {

    private final ProfessionalSchedulePort schedulePort;
    private final AppointmentOccupancyPort occupancyPort;
    private final Clock clock;

    @Override
    public List<AvailableSlot> getAvailability(Long professionalId, LocalDate from, LocalDate to) {
        LocalDateTime now = LocalDateTime.now(clock);
        AvailabilityRange.validate(from, to, now.toLocalDate());

        List<ScheduleBlock> schedule = schedulePort
            .findSchedule(professionalId)
            .orElseThrow(() -> new ProfessionalNotFoundException(professionalId));
        if (schedule.isEmpty()) {
            return List.of();
        }

        // Las ocupaciones se piden en cada consulta: cambian todo el tiempo y no se cachean.
        List<Occupancy> occupancies = occupancyPort.findOccupancies(professionalId, from, to);

        return WeeklyAgenda.build(schedule, occupancies, from, to, now)
            .stream()
            .filter(AgendaSlot::isAvailable)
            .map(slot -> AvailableSlot.builder().date(slot.getDate()).startTime(slot.getStartTime()).endTime(slot.getEndTime()).build())
            .toList();
    }
}
