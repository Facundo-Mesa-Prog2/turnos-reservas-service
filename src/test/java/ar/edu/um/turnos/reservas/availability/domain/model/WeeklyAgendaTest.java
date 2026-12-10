package ar.edu.um.turnos.reservas.availability.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class WeeklyAgendaTest {

    /** Un lunes. */
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDateTime BEFORE_MONDAY = MONDAY.minusDays(1).atTime(12, 0);

    /** Lunes de 09:00 a 11:00, turnos de 30 minutos: 09:00, 09:30, 10:00 y 10:30. */
    private static final List<ScheduleBlock> SCHEDULE = List.of(
        ScheduleBlock.builder()
            .dayOfWeek(DayOfWeek.MONDAY)
            .startTime(LocalTime.of(9, 0))
            .endTime(LocalTime.of(11, 0))
            .slotDurationMinutes(30)
            .build()
    );

    private static Occupancy occupancy(int hour, int minute, String status) {
        return Occupancy.builder().date(MONDAY).startTime(LocalTime.of(hour, minute)).status(status).build();
    }

    private static List<SlotStatus> statuses(List<AgendaSlot> agenda) {
        return agenda.stream().map(AgendaSlot::getStatus).toList();
    }

    @Test
    void occupiedSlotsStayInTheAgendaWithTheirStatus() {
        List<AgendaSlot> agenda = WeeklyAgenda.build(
            SCHEDULE,
            List.of(occupancy(9, 30, "CONFIRMED"), occupancy(10, 0, "HELD")),
            MONDAY,
            MONDAY,
            BEFORE_MONDAY
        );

        assertThat(agenda)
            .extracting(AgendaSlot::getStartTime)
            .containsExactly(LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0), LocalTime.of(10, 30));
        assertThat(statuses(agenda)).containsExactly(SlotStatus.AVAILABLE, SlotStatus.RESERVED, SlotStatus.HELD, SlotStatus.AVAILABLE);
    }

    @Test
    void fullyBookedProfessionalStillShowsTheirAgenda() {
        List<AgendaSlot> agenda = WeeklyAgenda.build(
            SCHEDULE,
            List.of(occupancy(9, 0, "CONFIRMED"), occupancy(9, 30, "CONFIRMED"), occupancy(10, 0, "CONFIRMED"), occupancy(10, 30, "HELD")),
            MONDAY,
            MONDAY,
            BEFORE_MONDAY
        );

        // Es justamente el caso que motiva la agenda: nada libre, pero se ve que atiende.
        assertThat(agenda).hasSize(4).noneMatch(AgendaSlot::isAvailable);
    }

    @Test
    void confirmedWinsWhenTheSameSlotAppearsTwice() {
        List<AgendaSlot> agenda = WeeklyAgenda.build(
            SCHEDULE,
            List.of(occupancy(9, 0, "HELD"), occupancy(9, 0, "CONFIRMED")),
            MONDAY,
            MONDAY,
            BEFORE_MONDAY
        );

        assertThat(agenda.get(0).getStatus()).isEqualTo(SlotStatus.RESERVED);
    }

    @Test
    void unknownCatedraStatusIsNeverOfferedAsAvailable() {
        List<AgendaSlot> agenda = WeeklyAgenda.build(SCHEDULE, List.of(occupancy(9, 0, "ALGO_NUEVO")), MONDAY, MONDAY, BEFORE_MONDAY);

        assertThat(agenda.get(0).getStatus()).isEqualTo(SlotStatus.RESERVED);
    }

    @Test
    void slotsAlreadyStartedAreLeftOut() {
        List<AgendaSlot> agenda = WeeklyAgenda.build(SCHEDULE, List.of(), MONDAY, MONDAY, MONDAY.atTime(9, 45));

        assertThat(agenda).extracting(AgendaSlot::getStartTime).containsExactly(LocalTime.of(10, 0), LocalTime.of(10, 30));
    }
}
