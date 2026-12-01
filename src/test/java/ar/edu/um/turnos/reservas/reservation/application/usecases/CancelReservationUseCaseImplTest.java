package ar.edu.um.turnos.reservas.reservation.application.usecases;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.reservation.application.exception.CancellationTooLateException;
import ar.edu.um.turnos.reservas.reservation.application.exception.CatedraRejectedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationAccessDeniedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationNotCancellableException;
import ar.edu.um.turnos.reservas.reservation.application.service.ReservationStateService;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.AppointmentCancellationPort;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CancelReservationUseCaseImplTest {

    private static final ZoneId ARGENTINA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate APPOINTMENT_DATE = LocalDate.of(2026, 12, 2);
    private static final LocalTime APPOINTMENT_TIME = LocalTime.of(12, 30);

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private AppointmentCancellationPort cancellationPort;

    @Mock
    private ReservationStateService reservationStateService;

    private Reservation reservation;

    @BeforeEach
    void setUp() {
        reservation = Reservation.builder()
            .reservationProcessId("process-1")
            .userLogin("ana")
            .date(APPOINTMENT_DATE)
            .startTime(APPOINTMENT_TIME)
            .status(ReservationStatus.CONFIRMED)
            .build();
        when(reservationRepository.findByReservationProcessId("process-1")).thenReturn(Optional.of(reservation));
    }

    /** Caso de uso con el reloj fijado a "minutos" antes del turno, en hora argentina. */
    private CancelReservationUseCaseImpl minutesBeforeTheAppointment(long minutes) {
        LocalDateTime now = LocalDateTime.of(APPOINTMENT_DATE, APPOINTMENT_TIME).minusMinutes(minutes);
        Clock clock = Clock.fixed(now.atZone(ARGENTINA).toInstant(), ARGENTINA);
        return new CancelReservationUseCaseImpl(
            reservationRepository,
            cancellationPort,
            reservationStateService,
            clock,
            Duration.ofMinutes(40)
        );
    }

    @Test
    void cancelsWithEnoughAdvance() {
        CancelReservationUseCaseImpl useCase = minutesBeforeTheAppointment(120);
        when(reservationStateService.markCancelled(any(), any())).thenReturn(reservation);

        useCase.cancelReservation("process-1", "ana");

        verify(cancellationPort).cancel("process-1", CancelReservationUseCaseImpl.CANCELLATION_REASON);
        verify(reservationStateService).markCancelled(any(), any());
    }

    @Test
    void exactlyFortyMinutesBeforeIsStillAllowed() {
        CancelReservationUseCaseImpl useCase = minutesBeforeTheAppointment(40);
        when(reservationStateService.markCancelled(any(), any())).thenReturn(reservation);

        useCase.cancelReservation("process-1", "ana");

        verify(cancellationPort).cancel(any(), any());
    }

    @Test
    void lessThanFortyMinutesBeforeIsRejected() {
        CancelReservationUseCaseImpl useCase = minutesBeforeTheAppointment(39);

        assertThatThrownBy(() -> useCase.cancelReservation("process-1", "ana")).isInstanceOf(CancellationTooLateException.class);
        verify(cancellationPort, never()).cancel(any(), any());
    }

    @Test
    void anotherUserCannotCancel() {
        CancelReservationUseCaseImpl useCase = minutesBeforeTheAppointment(120);

        assertThatThrownBy(() -> useCase.cancelReservation("process-1", "juan")).isInstanceOf(ReservationAccessDeniedException.class);
        verify(cancellationPort, never()).cancel(any(), any());
    }

    @Test
    void alreadyCancelledReturnsItsStateWithoutCallingTheCatedra() {
        reservation.transitionTo(ReservationStatus.CANCELLED, "CANCELLED_BY_USER", null);
        CancelReservationUseCaseImpl useCase = minutesBeforeTheAppointment(120);

        assertThat(useCase.cancelReservation("process-1", "ana").getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        verify(cancellationPort, never()).cancel(any(), any());
    }

    @Test
    void processNotConfirmedCannotBeCancelled() {
        Reservation waiting = Reservation.builder()
            .reservationProcessId("process-1")
            .userLogin("ana")
            .date(APPOINTMENT_DATE)
            .startTime(APPOINTMENT_TIME)
            .status(ReservationStatus.WAITING_FOR_PHONE)
            .build();
        when(reservationRepository.findByReservationProcessId("process-1")).thenReturn(Optional.of(waiting));
        CancelReservationUseCaseImpl useCase = minutesBeforeTheAppointment(120);

        assertThatThrownBy(() -> useCase.cancelReservation("process-1", "ana")).isInstanceOf(ReservationNotCancellableException.class);
    }

    @Test
    void catedraRejectionIsReportedAsNotCancellable() {
        CancelReservationUseCaseImpl useCase = minutesBeforeTheAppointment(120);
        doThrow(new CatedraRejectedException(409, "RESERVATION_NOT_CANCELLABLE", null)).when(cancellationPort).cancel(any(), any());

        assertThatThrownBy(() -> useCase.cancelReservation("process-1", "ana")).isInstanceOf(ReservationNotCancellableException.class);
        verify(reservationStateService, never()).markCancelled(any(), any());
    }

    @Test
    void ifTheCatedraDoesNotAnswerTheLocalStateDoesNotChange() {
        CancelReservationUseCaseImpl useCase = minutesBeforeTheAppointment(120);
        doThrow(new ExternalServiceUnavailableException("la catedra", new RuntimeException("timeout")))
            .when(cancellationPort)
            .cancel(any(), any());

        assertThatThrownBy(() -> useCase.cancelReservation("process-1", "ana")).isInstanceOf(ExternalServiceUnavailableException.class);
        verify(reservationStateService, never()).markCancelled(any(), any());
    }
}
