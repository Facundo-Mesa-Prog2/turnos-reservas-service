package ar.edu.um.turnos.reservas.availability.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScheduleBlockTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    private ScheduleBlock block(String start, String end, int minutes) {
        return ScheduleBlock.builder()
            .dayOfWeek(DayOfWeek.MONDAY)
            .startTime(LocalTime.parse(start))
            .endTime(LocalTime.parse(end))
            .slotDurationMinutes(minutes)
            .build();
    }

    @Test
    void generatesConsecutiveSlotsForItsDay() {
        List<AvailableSlot> slots = block("12:00", "15:00", 30).slotsOn(MONDAY);

        assertThat(slots).hasSize(6);
        assertThat(slots.get(0).getStartTime()).isEqualTo(LocalTime.of(12, 0));
        assertThat(slots.get(0).getEndTime()).isEqualTo(LocalTime.of(12, 30));
        assertThat(slots.get(5).getStartTime()).isEqualTo(LocalTime.of(14, 30));
    }

    @Test
    void generatesNothingForOtherDays() {
        assertThat(block("12:00", "15:00", 30).slotsOn(MONDAY.plusDays(1))).isEmpty();
    }

    @Test
    void discardsSlotThatDoesNotFitCompletely() {
        List<AvailableSlot> slots = block("09:00", "10:45", 30).slotsOn(MONDAY);

        assertThat(slots)
            .extracting(AvailableSlot::getStartTime)
            .containsExactly(LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0));
    }

    @Test
    void doesNotWrapAroundMidnight() {
        List<AvailableSlot> slots = block("23:00", "23:59", 30).slotsOn(MONDAY);

        assertThat(slots).extracting(AvailableSlot::getStartTime).containsExactly(LocalTime.of(23, 0));
    }

    @Test
    void invalidDurationGeneratesNothing() {
        assertThat(block("09:00", "12:00", 0).slotsOn(MONDAY)).isEmpty();
    }
}
