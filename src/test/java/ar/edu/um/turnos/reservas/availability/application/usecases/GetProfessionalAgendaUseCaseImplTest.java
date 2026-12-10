package ar.edu.um.turnos.reservas.availability.application.usecases;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.um.turnos.reservas.availability.application.exception.InvalidAvailabilityRangeException;
import ar.edu.um.turnos.reservas.availability.application.exception.ProfessionalNotFoundException;
import ar.edu.um.turnos.reservas.availability.domain.model.AgendaSlot;
import ar.edu.um.turnos.reservas.availability.domain.model.Occupancy;
import ar.edu.um.turnos.reservas.availability.domain.model.ScheduleBlock;
import ar.edu.um.turnos.reservas.availability.domain.model.SlotStatus;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.AppointmentOccupancyPort;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.ProfessionalSchedulePort;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetProfessionalAgendaUseCaseImplTest {

    private static final ZoneId ARGENTINA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);

    @Mock
    private ProfessionalSchedulePort schedulePort;

    @Mock
    private AppointmentOccupancyPort occupancyPort;

    private GetProfessionalAgendaUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(MONDAY.minusDays(1).atTime(12, 0).atZone(ARGENTINA).toInstant(), ARGENTINA);
        useCase = new GetProfessionalAgendaUseCaseImpl(schedulePort, occupancyPort, clock);
    }

    @Test
    void returnsFreeAndOccupiedSlots() {
        when(schedulePort.findSchedule(15L)).thenReturn(
            Optional.of(
                List.of(
                    ScheduleBlock.builder()
                        .dayOfWeek(DayOfWeek.MONDAY)
                        .startTime(LocalTime.of(9, 0))
                        .endTime(LocalTime.of(10, 0))
                        .slotDurationMinutes(30)
                        .build()
                )
            )
        );
        when(occupancyPort.findOccupancies(15L, MONDAY, MONDAY)).thenReturn(
            List.of(Occupancy.builder().date(MONDAY).startTime(LocalTime.of(9, 30)).status("CONFIRMED").build())
        );

        List<AgendaSlot> agenda = useCase.getAgenda(15L, MONDAY, MONDAY);

        assertThat(agenda).extracting(AgendaSlot::getStatus).containsExactly(SlotStatus.AVAILABLE, SlotStatus.RESERVED);
    }

    @Test
    void unknownProfessionalIsNotFoundAndCatedraIsNotQueried() {
        when(schedulePort.findSchedule(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.getAgenda(99L, MONDAY, MONDAY)).isInstanceOf(ProfessionalNotFoundException.class);
        verify(occupancyPort, never()).findOccupancies(any(), any(), any());
    }

    @Test
    void sameRangeRulesAsAvailability() {
        assertThatThrownBy(() -> useCase.getAgenda(15L, MONDAY, MONDAY.plusDays(30))).isInstanceOf(InvalidAvailabilityRangeException.class);
        verify(schedulePort, never()).findSchedule(any());
    }
}
