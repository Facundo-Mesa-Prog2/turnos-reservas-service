package ar.edu.um.turnos.reservas.reservation.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.um.turnos.reservas.IntegrationTest;
import ar.edu.um.turnos.reservas.reservation.domain.model.RecoveryAction;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository.JpaReservationRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class ReservationStateServiceIT {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Autowired
    private ReservationStateService service;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private JpaReservationRepository jpaReservationRepository;

    private Reservation reservation;

    @BeforeEach
    void createWaitingProcess() {
        reservation = Reservation.fromHold(
            "process-state",
            "hold-state",
            "ana",
            "patient-uuid",
            15L,
            LocalDate.of(2026, 12, 7),
            LocalTime.of(9, 30),
            NOW.plusSeconds(600),
            NOW
        );
        reservation.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, NOW);
        reservationRepository.save(reservation);
    }

    @AfterEach
    void cleanUp() {
        jpaReservationRepository.deleteAll();
    }

    @Test
    void marksThePhoneAsSubmitted() {
        assertThat(service.markPhoneSubmitted("process-state", NOW).getStatus()).isEqualTo(ReservationStatus.PHONE_SUBMITTED);
    }

    @Test
    void doesNotOverwriteAConfirmationThatArrivedWhilePublishing() {
        // La confirmacion llego por Kafka antes de que se guardara PHONE_SUBMITTED.
        reservation.transitionTo(ReservationStatus.CONFIRMED, null, NOW);
        reservationRepository.save(reservation);

        service.markPhoneSubmitted("process-state", NOW);

        assertThat(reservationRepository.findByReservationProcessId("process-state").orElseThrow().getStatus()).isEqualTo(
            ReservationStatus.CONFIRMED
        );
    }

    @Test
    void cancellationIsAppliedOnlyOnce() {
        reservation.transitionTo(ReservationStatus.PHONE_SUBMITTED, null, NOW);
        reservation.transitionTo(ReservationStatus.CONFIRMED, null, NOW);
        reservationRepository.save(reservation);

        assertThat(service.markCancelled("process-state", NOW).getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        // El evento AppointmentCancelled que llega despues no cambia nada
        assertThat(service.markCancelled("process-state", NOW.plusSeconds(5)).getStatus()).isEqualTo(ReservationStatus.CANCELLED);
    }

    @Test
    void recoveryAppliesTheLostConfirmationWithItsCatedraId() {
        RecoveryAction confirm = new RecoveryAction(ReservationStatus.CONFIRMED, null, 8251L);

        assertThat(service.applyRecovery("process-state", confirm, NOW)).isTrue();

        Reservation stored = reservationRepository.findByReservationProcessId("process-state").orElseThrow();
        assertThat(stored.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(stored.getCatedraReservationId()).isEqualTo(8251L);
    }

    @Test
    void recoveryDoesNotReopenAProcessFinishedByKafkaInTheMeantime() {
        // Entre la consulta a la catedra y el bloqueo de la fila llego AppointmentProcessExpired.
        reservation.transitionTo(ReservationStatus.EXPIRED, "HOLD_EXPIRED", NOW);
        reservationRepository.save(reservation);
        RecoveryAction invalid = new RecoveryAction(ReservationStatus.INVALID, RecoveryAction.RECOVERED_FAILED, null);

        assertThat(service.applyRecovery("process-state", invalid, NOW)).isFalse();
        assertThat(reservationRepository.findByReservationProcessId("process-state").orElseThrow().getStatus()).isEqualTo(
            ReservationStatus.EXPIRED
        );
    }
}
