package ar.edu.um.turnos.reservas.availability.application.usecases;

import ar.edu.um.turnos.reservas.availability.application.exception.ProfessionalNotFoundException;
import ar.edu.um.turnos.reservas.availability.domain.model.AgendaSlot;
import ar.edu.um.turnos.reservas.availability.domain.model.ScheduleBlock;
import ar.edu.um.turnos.reservas.availability.domain.model.WeeklyAgenda;
import ar.edu.um.turnos.reservas.availability.domain.ports.in.GetProfessionalAgendaUseCase;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.AppointmentOccupancyPort;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.ProfessionalSchedulePort;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Igual que la disponibilidad, pero devuelve tambien los turnos ocupados con su estado. Con un
 * profesional muy pedido, la disponibilidad sola puede venir vacia y el usuario no sabe si el
 * profesional no atiende o si esta todo tomado; la agenda lo deja claro.
 */
@Component
@RequiredArgsConstructor
public class GetProfessionalAgendaUseCaseImpl implements GetProfessionalAgendaUseCase {

    private final ProfessionalSchedulePort schedulePort;
    private final AppointmentOccupancyPort occupancyPort;
    private final Clock clock;

    @Override
    public List<AgendaSlot> getAgenda(Long professionalId, LocalDate from, LocalDate to) {
        LocalDateTime now = LocalDateTime.now(clock);
        AvailabilityRange.validate(from, to, now.toLocalDate());

        List<ScheduleBlock> schedule = schedulePort
            .findSchedule(professionalId)
            .orElseThrow(() -> new ProfessionalNotFoundException(professionalId));
        if (schedule.isEmpty()) {
            return List.of();
        }

        return WeeklyAgenda.build(schedule, occupancyPort.findOccupancies(professionalId, from, to), from, to, now);
    }
}
