package ar.edu.um.turnos.reservas.availability.application.usecases;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.availability.application.exception.InvalidAvailabilityRangeException;
import ar.edu.um.turnos.reservas.availability.application.exception.ProfessionalNotFoundException;
import ar.edu.um.turnos.reservas.availability.domain.model.AvailableSlot;
import ar.edu.um.turnos.reservas.availability.domain.model.Occupancy;
import ar.edu.um.turnos.reservas.availability.domain.model.ScheduleBlock;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.AppointmentOccupancyPort;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.ProfessionalSchedulePort;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
class GetAvailabilityUseCaseImplTest {

    private static final ZoneId ARGENTINA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final Long ANA_TORRES = 15L;
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    @Mock
    private ProfessionalSchedulePort schedulePort;

    @Mock
    private AppointmentOccupancyPort occupancyPort;

    private GetAvailabilityUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCaseAt(LocalDateTime.of(2026, 12, 1, 10, 0));
    }

    private void useCaseAt(LocalDateTime now) {
        Clock clock = Clock.fixed(now.atZone(ARGENTINA).toInstant(), ARGENTINA);
        useCase = new GetAvailabilityUseCaseImpl(schedulePort, occupancyPort, clock);
    }

    private static ScheduleBlock mondayFrom12To15() {
        return ScheduleBlock.builder()
            .dayOfWeek(DayOfWeek.MONDAY)
            .startTime(LocalTime.of(12, 0))
            .endTime(LocalTime.of(15, 0))
            .slotDurationMinutes(30)
            .build();
    }

    private static Occupancy occupied(LocalDate date, String time, String status) {
        return Occupancy.builder().date(date).startTime(LocalTime.parse(time)).status(status).build();
    }

    @Test
    void anaTorresExampleFromTheUseCase() {
        when(schedulePort.findSchedule(ANA_TORRES)).thenReturn(Optional.of(List.of(mondayFrom12To15())));
        when(occupancyPort.findOccupancies(ANA_TORRES, MONDAY, MONDAY)).thenReturn(
            List.of(occupied(MONDAY, "12:30", "CONFIRMED"), occupied(MONDAY, "13:00", "HELD"))
        );

        List<AvailableSlot> slots = useCase.getAvailability(ANA_TORRES, MONDAY, MONDAY);

        assertThat(slots)
            .extracting(AvailableSlot::getStartTime)
            .containsExactly(LocalTime.of(12, 0), LocalTime.of(13, 30), LocalTime.of(14, 0), LocalTime.of(14, 30));
    }

    @Test
    void onlyDaysMatchingTheScheduleHaveSlots() {
        when(schedulePort.findSchedule(ANA_TORRES)).thenReturn(Optional.of(List.of(mondayFrom12To15())));
        when(occupancyPort.findOccupancies(any(), any(), any())).thenReturn(List.of());

        List<AvailableSlot> slots = useCase.getAvailability(ANA_TORRES, MONDAY, MONDAY.plusDays(7));

        assertThat(slots).hasSize(12).extracting(AvailableSlot::getDate).containsOnly(MONDAY, MONDAY.plusDays(7));
    }

    @Test
    void forTodayDiscardsSlotsAlreadyStarted() {
        useCaseAt(LocalDateTime.of(2026, 12, 7, 13, 10));
        when(schedulePort.findSchedule(ANA_TORRES)).thenReturn(Optional.of(List.of(mondayFrom12To15())));
        when(occupancyPort.findOccupancies(any(), any(), any())).thenReturn(List.of());

        List<AvailableSlot> slots = useCase.getAvailability(ANA_TORRES, MONDAY, MONDAY);

        assertThat(slots)
            .extracting(AvailableSlot::getStartTime)
            .containsExactly(LocalTime.of(13, 30), LocalTime.of(14, 0), LocalTime.of(14, 30));
    }

    @Test
    void rangeCannotStartBeforeToday() {
        assertThatThrownBy(() -> useCase.getAvailability(ANA_TORRES, LocalDate.of(2026, 11, 30), MONDAY)).isInstanceOf(
            InvalidAvailabilityRangeException.class
        );
        verify(schedulePort, never()).findSchedule(any());
    }

    @Test
    void rangeCannotExceedThirtyDays() {
        LocalDate from = LocalDate.of(2026, 12, 1);

        assertThatThrownBy(() -> useCase.getAvailability(ANA_TORRES, from, from.plusDays(30))).isInstanceOf(
            InvalidAvailabilityRangeException.class
        );
    }

    @Test
    void thirtyDaysIsTheMaximumAllowed() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        when(schedulePort.findSchedule(ANA_TORRES)).thenReturn(Optional.of(List.of()));

        assertThat(useCase.getAvailability(ANA_TORRES, from, from.plusDays(29))).isEmpty();
    }

    @Test
    void endCannotBeBeforeStart() {
        assertThatThrownBy(() -> useCase.getAvailability(ANA_TORRES, MONDAY, MONDAY.minusDays(1))).isInstanceOf(
            InvalidAvailabilityRangeException.class
        );
    }

    @Test
    void unknownProfessionalIsNotFoundAndCatedraIsNotQueried() {
        when(schedulePort.findSchedule(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.getAvailability(99L, MONDAY, MONDAY)).isInstanceOf(ProfessionalNotFoundException.class);
        verify(occupancyPort, never()).findOccupancies(any(), any(), any());
    }

    @Test
    void professionalWithoutScheduleHasNoSlotsAndCatedraIsNotQueried() {
        when(schedulePort.findSchedule(ANA_TORRES)).thenReturn(Optional.of(List.of()));

        assertThat(useCase.getAvailability(ANA_TORRES, MONDAY, MONDAY)).isEmpty();
        verify(occupancyPort, never()).findOccupancies(any(), any(), any());
    }

    @Test
    void whenCatedraFailsNoUnverifiedSlotsAreReturned() {
        when(schedulePort.findSchedule(ANA_TORRES)).thenReturn(Optional.of(List.of(mondayFrom12To15())));
        when(occupancyPort.findOccupancies(any(), any(), any())).thenThrow(
            new ExternalServiceUnavailableException("la catedra", new RuntimeException("timeout"))
        );

        assertThatThrownBy(() -> useCase.getAvailability(ANA_TORRES, MONDAY, MONDAY)).isInstanceOf(
            ExternalServiceUnavailableException.class
        );
    }

    @Test
    void allSlotsOccupiedGivesEmptyList() {
        when(schedulePort.findSchedule(ANA_TORRES)).thenReturn(Optional.of(List.of(mondayFrom12To15())));
        List<Occupancy> all = mondayFrom12To15()
            .slotsOn(MONDAY)
            .stream()
            .map(slot -> occupied(MONDAY, slot.getStartTime().toString(), "CONFIRMED"))
            .toList();
        when(occupancyPort.findOccupancies(any(), any(), any())).thenReturn(all);

        assertThat(useCase.getAvailability(ANA_TORRES, MONDAY, MONDAY)).isEmpty();
    }
}
