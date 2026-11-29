package ar.edu.um.turnos.reservas.availability.application.usecases;

import ar.edu.um.turnos.reservas.availability.application.exception.InvalidAvailabilityRangeException;
import ar.edu.um.turnos.reservas.availability.application.exception.ProfessionalNotFoundException;
import ar.edu.um.turnos.reservas.availability.domain.model.AvailableSlot;
import ar.edu.um.turnos.reservas.availability.domain.model.Occupancy;
import ar.edu.um.turnos.reservas.availability.domain.model.ScheduleBlock;
import ar.edu.um.turnos.reservas.availability.domain.ports.in.GetAvailabilityUseCase;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.AppointmentOccupancyPort;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.ProfessionalSchedulePort;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GetAvailabilityUseCaseImpl implements GetAvailabilityUseCase {

    static final int MAX_RANGE_DAYS = 30;

    private final ProfessionalSchedulePort schedulePort;
    private final AppointmentOccupancyPort occupancyPort;
    private final Clock clock;

    @Override
    public List<AvailableSlot> getAvailability(Long professionalId, LocalDate from, LocalDate to) {
        LocalDateTime now = LocalDateTime.now(clock);
        validateRange(from, to, now.toLocalDate());

        List<ScheduleBlock> schedule = schedulePort
            .findSchedule(professionalId)
            .orElseThrow(() -> new ProfessionalNotFoundException(professionalId));
        if (schedule.isEmpty()) {
            return List.of();
        }

        // Las ocupaciones se piden en cada consulta: cambian todo el tiempo y no se cachean.
        Set<LocalDateTime> occupied = occupancyPort
            .findOccupancies(professionalId, from, to)
            .stream()
            .map(Occupancy::startDateTime)
            .collect(Collectors.toSet());

        return from
            .datesUntil(to.plusDays(1))
            .flatMap(date -> schedule.stream().flatMap(block -> block.slotsOn(date).stream()))
            .filter(slot -> !occupied.contains(slot.startDateTime()))
            .filter(slot -> slot.startDateTime().isAfter(now))
            .sorted(Comparator.comparing(AvailableSlot::startDateTime))
            .toList();
    }

    private void validateRange(LocalDate from, LocalDate to, LocalDate today) {
        if (from.isBefore(today)) {
            throw new InvalidAvailabilityRangeException("El rango no puede empezar antes de hoy.");
        }
        if (to.isBefore(from)) {
            throw new InvalidAvailabilityRangeException("La fecha final no puede ser anterior a la inicial.");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_RANGE_DAYS) {
            throw new InvalidAvailabilityRangeException("El rango no puede superar " + MAX_RANGE_DAYS + " dias.");
        }
    }
}
