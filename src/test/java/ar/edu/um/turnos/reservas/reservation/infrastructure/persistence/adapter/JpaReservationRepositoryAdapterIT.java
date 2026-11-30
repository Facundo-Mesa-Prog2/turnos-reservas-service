package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.um.turnos.reservas.IntegrationTest;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository.JpaReservationRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class JpaReservationRepositoryAdapterIT {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Autowired
    private ReservationRepository repository;

    @Autowired
    private JpaReservationRepository jpaRepository;

    @AfterEach
    void cleanUp() {
        jpaRepository.deleteAll();
    }

    private Reservation newReservation() {
        return Reservation.fromHold(
            "process-1",
            "hold-1",
            "ana",
            "patient-uuid",
            15L,
            LocalDate.of(2026, 12, 7),
            LocalTime.of(9, 30),
            NOW.plusSeconds(600),
            NOW
        );
    }

    @Test
    void savesAndReadsBackEveryField() {
        repository.save(newReservation());

        Reservation found = repository.findByReservationProcessId("process-1").orElseThrow();

        assertThat(found.getStatus()).isEqualTo(ReservationStatus.HELD);
        assertThat(found.getUserLogin()).isEqualTo("ana");
        assertThat(found.getDate()).isEqualTo(LocalDate.of(2026, 12, 7));
        assertThat(found.getStartTime()).isEqualTo(LocalTime.of(9, 30));
        assertThat(found.getExpiresAt()).isEqualTo(NOW.plusSeconds(600));
    }

    @Test
    void savingAgainUpdatesTheSameProcess() {
        Reservation reservation = repository.save(newReservation());
        reservation.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, NOW.plusSeconds(5));
        repository.save(reservation);

        assertThat(jpaRepository.count()).isEqualTo(1);
        assertThat(repository.findByReservationProcessId("process-1").orElseThrow().getStatus()).isEqualTo(
            ReservationStatus.WAITING_FOR_PHONE
        );
    }

    @Test
    void unknownProcessIsEmpty() {
        assertThat(repository.findByReservationProcessId("nope")).isEmpty();
    }
}
