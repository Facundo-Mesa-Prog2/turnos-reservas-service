package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.um.turnos.reservas.IntegrationTest;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageRequest;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageResult;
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

    @Test
    void findsOnlyProcessesThatAreNotFinished() {
        Reservation held = repository.save(reservationOf("p-held", "ana", LocalDate.of(2026, 12, 7), LocalTime.of(9, 0)));
        Reservation submitted = reservationOf("p-submitted", "ana", LocalDate.of(2026, 12, 7), LocalTime.of(10, 0));
        submitted.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, NOW);
        submitted.transitionTo(ReservationStatus.PHONE_SUBMITTED, null, NOW);
        repository.save(submitted);
        Reservation confirmed = reservationOf("p-confirmed", "ana", LocalDate.of(2026, 12, 7), LocalTime.of(11, 0));
        confirmed.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, NOW);
        confirmed.transitionTo(ReservationStatus.CONFIRMED, null, NOW);
        repository.save(confirmed);
        Reservation expired = reservationOf("p-expired", "ana", LocalDate.of(2026, 12, 7), LocalTime.of(12, 0));
        expired.transitionTo(ReservationStatus.EXPIRED, "HOLD_EXPIRED", NOW);
        repository.save(expired);

        assertThat(repository.findUnfinished())
            .extracting(Reservation::getReservationProcessId)
            .containsExactlyInAnyOrder(held.getReservationProcessId(), "p-submitted");
    }

    private Reservation reservationOf(String processId, String login, LocalDate date, LocalTime time) {
        return Reservation.fromHold(processId, "hold-" + processId, login, "patient-" + login, 15L, date, time, NOW.plusSeconds(600), NOW);
    }

    @Test
    void eachUserOnlySeesTheirOwnReservations() {
        repository.save(reservationOf("p-ana-1", "ana", LocalDate.of(2026, 12, 7), LocalTime.of(9, 0)));
        repository.save(reservationOf("p-ana-2", "ana", LocalDate.of(2026, 12, 8), LocalTime.of(9, 0)));
        repository.save(reservationOf("p-juan", "juan", LocalDate.of(2026, 12, 7), LocalTime.of(10, 0)));

        PageResult<Reservation> anas = repository.findByUserLogin("ana", PageRequest.builder().page(0).size(20).build());

        assertThat(anas.getTotalElements()).isEqualTo(2);
        assertThat(anas.getContent()).extracting(Reservation::getUserLogin).containsOnly("ana");
    }

    @Test
    void latestAppointmentComesFirstAndPagesAreCut() {
        repository.save(reservationOf("p-1", "ana", LocalDate.of(2026, 12, 7), LocalTime.of(9, 0)));
        repository.save(reservationOf("p-2", "ana", LocalDate.of(2026, 12, 7), LocalTime.of(11, 0)));
        repository.save(reservationOf("p-3", "ana", LocalDate.of(2026, 12, 9), LocalTime.of(9, 0)));

        PageResult<Reservation> firstPage = repository.findByUserLogin("ana", PageRequest.builder().page(0).size(2).build());

        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getContent()).extracting(Reservation::getReservationProcessId).containsExactly("p-3", "p-2");
    }

    @Test
    void userWithoutReservationsGetsAnEmptyPage() {
        PageResult<Reservation> page = repository.findByUserLogin("nadie", PageRequest.builder().page(0).size(20).build());

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }
}
