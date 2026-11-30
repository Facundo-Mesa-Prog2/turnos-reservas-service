package ar.edu.um.turnos.reservas.reservation.application.usecases;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.reservation.application.exception.InvalidPhoneNumberException;
import ar.edu.um.turnos.reservas.reservation.application.exception.PhoneNotExpectedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationAccessDeniedException;
import ar.edu.um.turnos.reservas.reservation.application.service.ReservationStateService;
import ar.edu.um.turnos.reservas.reservation.domain.model.PhoneSubmission;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.PhoneSubmissionPort;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SubmitPhoneUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private PhoneSubmissionPort phoneSubmissionPort;

    @Mock
    private ReservationStateService reservationStateService;

    private SubmitPhoneUseCaseImpl useCase;

    private Reservation reservation;

    @BeforeEach
    void setUp() {
        useCase = new SubmitPhoneUseCaseImpl(
            reservationRepository,
            phoneSubmissionPort,
            reservationStateService,
            Clock.fixed(NOW, ZoneOffset.UTC)
        );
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
        reservation.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, NOW);
        reservation.registerPhoneRequest("request-1", NOW);
        when(reservationRepository.findByReservationProcessId("process-1")).thenReturn(Optional.of(reservation));
    }

    @Test
    void publishesNormalizedPhoneWithTheRequestEventId() {
        when(reservationStateService.markPhoneSubmitted("process-1", NOW)).thenReturn(reservation);

        useCase.submitPhone("process-1", "ana", "+54 9 261 555-1234");

        ArgumentCaptor<PhoneSubmission> sent = ArgumentCaptor.forClass(PhoneSubmission.class);
        verify(phoneSubmissionPort).publish(sent.capture());
        assertThat(sent.getValue().getPhoneNumber()).isEqualTo("+5492615551234");
        assertThat(sent.getValue().getRequestEventId()).isEqualTo("request-1");
        assertThat(sent.getValue().getHoldId()).isEqualTo("hold-1");
        assertThat(sent.getValue().getEventId()).startsWith("phone-submitted-");
        verify(reservationStateService).markPhoneSubmitted("process-1", NOW);
    }

    @Test
    void retryAfterRejectionIsAllowed() {
        reservation.transitionTo(ReservationStatus.PHONE_SUBMITTED, null, NOW);
        reservation.transitionTo(ReservationStatus.PHONE_REJECTED, "INVALID_PHONE_NUMBER", NOW);
        when(reservationStateService.markPhoneSubmitted("process-1", NOW)).thenReturn(reservation);

        useCase.submitPhone("process-1", "ana", "2615551234");

        verify(phoneSubmissionPort).publish(any());
    }

    @Test
    void invalidPhoneIsRejectedBeforePublishing() {
        assertThatThrownBy(() -> useCase.submitPhone("process-1", "ana", "123")).isInstanceOf(InvalidPhoneNumberException.class);
        verify(phoneSubmissionPort, never()).publish(any());
    }

    @Test
    void anotherUserCannotSubmitThePhone() {
        assertThatThrownBy(() -> useCase.submitPhone("process-1", "juan", "2615551234")).isInstanceOf(
            ReservationAccessDeniedException.class
        );
        verify(phoneSubmissionPort, never()).publish(any());
    }

    @Test
    void finishedProcessDoesNotExpectAPhone() {
        reservation.transitionTo(ReservationStatus.EXPIRED, "HOLD_EXPIRED", NOW);

        assertThatThrownBy(() -> useCase.submitPhone("process-1", "ana", "2615551234")).isInstanceOf(PhoneNotExpectedException.class);
        verify(phoneSubmissionPort, never()).publish(any());
    }

    @Test
    void phoneCannotBeSentBeforeTheCatedraAsksForIt() {
        Reservation withoutRequest = Reservation.fromHold(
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
        withoutRequest.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, NOW);
        when(reservationRepository.findByReservationProcessId("process-1")).thenReturn(Optional.of(withoutRequest));

        assertThatThrownBy(() -> useCase.submitPhone("process-1", "ana", "2615551234")).isInstanceOf(PhoneNotExpectedException.class);
    }

    @Test
    void expiredByTimeDoesNotPublish() {
        useCase = new SubmitPhoneUseCaseImpl(
            reservationRepository,
            phoneSubmissionPort,
            reservationStateService,
            Clock.fixed(NOW.plusSeconds(601), ZoneOffset.UTC)
        );

        assertThatThrownBy(() -> useCase.submitPhone("process-1", "ana", "2615551234")).isInstanceOf(PhoneNotExpectedException.class);
        verify(phoneSubmissionPort, never()).publish(any());
    }

    @Test
    void ifPublishingFailsTheLocalStateDoesNotChange() {
        doThrow(new ExternalServiceUnavailableException("Kafka", new RuntimeException("timeout"))).when(phoneSubmissionPort).publish(any());

        assertThatThrownBy(() -> useCase.submitPhone("process-1", "ana", "2615551234")).isInstanceOf(
            ExternalServiceUnavailableException.class
        );
        verify(reservationStateService, never()).markPhoneSubmitted(any(), any());
    }
}
