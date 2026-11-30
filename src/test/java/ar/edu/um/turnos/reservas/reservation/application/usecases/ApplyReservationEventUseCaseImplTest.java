package ar.edu.um.turnos.reservas.reservation.application.usecases;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationEvent;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationEventType;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ProcessedEventRepository;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ApplyReservationEventUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private ProcessedEventRepository processedEventRepository;

    private ApplyReservationEventUseCaseImpl useCase;

    private Reservation reservation;

    @BeforeEach
    void setUp() {
        useCase = new ApplyReservationEventUseCaseImpl(reservationRepository, processedEventRepository, Clock.fixed(NOW, ZoneOffset.UTC));
        reservation = Reservation.fromHold(
            "process-1",
            "hold-1",
            "ana",
            "patient-uuid",
            15L,
            LocalDate.of(2026, 12, 7),
            LocalTime.of(9, 30),
            NOW.plusSeconds(600),
            NOW.minusSeconds(60)
        );
    }

    private ReservationEvent event(String eventId, ReservationEventType type) {
        return ReservationEvent.builder()
            .eventId(eventId)
            .type(type)
            .rawEventType(type.name())
            .reservationProcessId("process-1")
            .reason(type == ReservationEventType.APPOINTMENT_PROCESS_EXPIRED ? "HOLD_EXPIRED" : null)
            .catedraReservationId(type == ReservationEventType.APPOINTMENT_CONFIRMED ? 8251L : null)
            .build();
    }

    private void processExists() {
        when(reservationRepository.findByReservationProcessIdForUpdate("process-1")).thenReturn(Optional.of(reservation));
    }

    @Test
    void phoneRequestStoresTheRequestEventId() {
        processExists();
        reservation.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, NOW);

        useCase.applyEvent(event("request-1", ReservationEventType.ADDITIONAL_INFORMATION_REQUESTED));

        assertThat(reservation.getRequestEventId()).isEqualTo("request-1");
        verify(reservationRepository).save(reservation);
        verify(processedEventRepository).markProcessed("request-1", "ADDITIONAL_INFORMATION_REQUESTED", NOW);
    }

    @Test
    void phoneRequestAdvancesAProcessStillHeld() {
        processExists();

        useCase.applyEvent(event("request-1", ReservationEventType.ADDITIONAL_INFORMATION_REQUESTED));

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.WAITING_FOR_PHONE);
    }

    @Test
    void confirmationStoresTheCatedraReservationId() {
        processExists();
        reservation.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, NOW);
        reservation.transitionTo(ReservationStatus.PHONE_SUBMITTED, null, NOW);

        useCase.applyEvent(event("confirmation-1", ReservationEventType.APPOINTMENT_CONFIRMED));

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(reservation.getCatedraReservationId()).isEqualTo(8251L);
    }

    @Test
    void duplicateEventIsNotAppliedTwice() {
        when(processedEventRepository.isProcessed("confirmation-1")).thenReturn(true);

        useCase.applyEvent(event("confirmation-1", ReservationEventType.APPOINTMENT_CONFIRMED));

        verify(reservationRepository, never()).findByReservationProcessIdForUpdate(anyString());
        verify(reservationRepository, never()).save(any());
        verify(processedEventRepository, never()).markProcessed(anyString(), any(), any());
    }

    @Test
    void lateConfirmationDoesNotReopenAnExpiredProcess() {
        processExists();
        reservation.transitionTo(ReservationStatus.EXPIRED, "HOLD_EXPIRED", NOW);

        useCase.applyEvent(event("confirmation-1", ReservationEventType.APPOINTMENT_CONFIRMED));

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(reservation.getCatedraReservationId()).isNull();
        verify(processedEventRepository).markProcessed("confirmation-1", "APPOINTMENT_CONFIRMED", NOW);
    }

    @Test
    void expirationClosesThePendingProcess() {
        processExists();

        useCase.applyEvent(event("expired-1", ReservationEventType.APPOINTMENT_PROCESS_EXPIRED));

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(reservation.getStatusReason()).isEqualTo("HOLD_EXPIRED");
    }

    @Test
    void eventForUnknownProcessIsRecordedAndIgnored() {
        when(reservationRepository.findByReservationProcessIdForUpdate("process-1")).thenReturn(Optional.empty());

        useCase.applyEvent(event("confirmation-1", ReservationEventType.APPOINTMENT_CONFIRMED));

        verify(reservationRepository, never()).save(any());
        verify(processedEventRepository).markProcessed("confirmation-1", "APPOINTMENT_CONFIRMED", NOW);
    }
}
