package ar.edu.um.turnos.reservas.reservation.application.usecases;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.um.turnos.reservas.IntegrationTest;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationEvent;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationEventType;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.ApplyReservationEventUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository.JpaProcessedEventRepository;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository.JpaReservationRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Recuperacion 18.1 del anexo contra una base real: el mismo evento dos veces deja el mismo estado. */
@IntegrationTest
class ApplyReservationEventUseCaseIT {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Autowired
    private ApplyReservationEventUseCase useCase;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private JpaReservationRepository jpaReservationRepository;

    @Autowired
    private JpaProcessedEventRepository jpaProcessedEventRepository;

    @BeforeEach
    void createWaitingProcess() {
        Reservation reservation = Reservation.fromHold(
            "process-it",
            "hold-it",
            "ana",
            "patient-uuid",
            15L,
            LocalDate.of(2026, 12, 7),
            LocalTime.of(9, 30),
            NOW.plusSeconds(600),
            NOW
        );
        reservation.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, NOW);
        reservation.transitionTo(ReservationStatus.PHONE_SUBMITTED, null, NOW);
        reservationRepository.save(reservation);
    }

    @AfterEach
    void cleanUp() {
        jpaReservationRepository.deleteAll();
        jpaProcessedEventRepository.deleteAll();
    }

    private ReservationEvent event(String eventId, ReservationEventType type, String reason) {
        return ReservationEvent.builder()
            .eventId(eventId)
            .type(type)
            .rawEventType(type.name())
            .reservationProcessId("process-it")
            .reason(reason)
            .catedraReservationId(8251L)
            .build();
    }

    @Test
    void duplicatedConfirmationKeepsTheSameFinalState() {
        useCase.applyEvent(event("confirmation-it", ReservationEventType.APPOINTMENT_CONFIRMED, null));
        useCase.applyEvent(event("confirmation-it", ReservationEventType.APPOINTMENT_CONFIRMED, null));

        Reservation stored = reservationRepository.findByReservationProcessId("process-it").orElseThrow();
        assertThat(stored.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(stored.getCatedraReservationId()).isEqualTo(8251L);
        assertThat(jpaProcessedEventRepository.count()).isEqualTo(1);
    }

    @Test
    void oldRejectionRedeliveredAfterRetryDoesNotMoveTheProcessBack() {
        useCase.applyEvent(event("rejection-it", ReservationEventType.ADDITIONAL_INFORMATION_REJECTED, "INVALID_PHONE_NUMBER"));
        Reservation retried = reservationRepository.findByReservationProcessId("process-it").orElseThrow();
        retried.transitionTo(ReservationStatus.PHONE_SUBMITTED, null, NOW.plusSeconds(30));
        reservationRepository.save(retried);

        // Kafka vuelve a entregar el rechazo viejo: por estado seria una transicion valida, por eventId no.
        useCase.applyEvent(event("rejection-it", ReservationEventType.ADDITIONAL_INFORMATION_REJECTED, "INVALID_PHONE_NUMBER"));

        assertThat(reservationRepository.findByReservationProcessId("process-it").orElseThrow().getStatus()).isEqualTo(
            ReservationStatus.PHONE_SUBMITTED
        );
    }

    @Test
    void lateEventCannotReopenAFinalState() {
        useCase.applyEvent(event("expired-it", ReservationEventType.APPOINTMENT_PROCESS_EXPIRED, "HOLD_EXPIRED"));
        useCase.applyEvent(event("confirmation-it", ReservationEventType.APPOINTMENT_CONFIRMED, null));

        assertThat(reservationRepository.findByReservationProcessId("process-it").orElseThrow().getStatus()).isEqualTo(
            ReservationStatus.EXPIRED
        );
    }
}
