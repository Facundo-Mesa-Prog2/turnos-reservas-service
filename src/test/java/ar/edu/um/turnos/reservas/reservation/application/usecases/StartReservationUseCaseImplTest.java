package ar.edu.um.turnos.reservas.reservation.application.usecases;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.availability.domain.model.AvailableSlot;
import ar.edu.um.turnos.reservas.availability.domain.ports.in.GetAvailabilityUseCase;
import ar.edu.um.turnos.reservas.reservation.application.exception.CatedraRejectedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationRejectedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.SlotNotAvailableException;
import ar.edu.um.turnos.reservas.reservation.domain.model.HoldGrant;
import ar.edu.um.turnos.reservas.reservation.domain.model.PatientIdentity;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.model.StartReservationCommand;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.AppointmentHoldPort;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.PatientIdentityRepository;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StartReservationUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);
    private static final LocalTime NINE_THIRTY = LocalTime.of(9, 30);

    @Mock
    private GetAvailabilityUseCase getAvailabilityUseCase;

    @Mock
    private PatientIdentityRepository patientIdentityRepository;

    @Mock
    private AppointmentHoldPort holdPort;

    @Mock
    private ReservationRepository reservationRepository;

    private StartReservationUseCaseImpl useCase;

    private final StartReservationCommand command = StartReservationCommand.builder()
        .userLogin("ana")
        .professionalId(15L)
        .date(MONDAY)
        .startTime(NINE_THIRTY)
        .patientFirstName("Ana")
        .patientLastName("Torres")
        .build();

    @BeforeEach
    void setUp() {
        useCase = new StartReservationUseCaseImpl(
            getAvailabilityUseCase,
            patientIdentityRepository,
            holdPort,
            reservationRepository,
            Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private void slotIsFree() {
        when(getAvailabilityUseCase.getAvailability(15L, MONDAY, MONDAY)).thenReturn(
            List.of(AvailableSlot.builder().date(MONDAY).startTime(NINE_THIRTY).endTime(LocalTime.of(10, 0)).build())
        );
        when(patientIdentityRepository.getOrCreate("ana", NOW)).thenReturn(
            PatientIdentity.builder().userLogin("ana").externalPatientId("patient-uuid").createdAt(NOW).build()
        );
        // lenient: en los casos de rechazo del hold no se llega a guardar
        lenient().when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void holdIsGranted() {
        when(holdPort.createHold(15L, MONDAY, NINE_THIRTY, "patient-uuid")).thenReturn(
            HoldGrant.builder().holdId("hold-1").reservationProcessId("process-1").expiresAt(NOW.plusSeconds(600)).build()
        );
    }

    @Test
    void happyPathEndsWaitingForPhone() {
        slotIsFree();
        holdIsGranted();

        Reservation reservation = useCase.startReservation(command);

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.WAITING_FOR_PHONE);
        assertThat(reservation.getReservationProcessId()).isEqualTo("process-1");
        assertThat(reservation.getExternalPatientId()).isEqualTo("patient-uuid");
        verify(holdPort).confirmHold("hold-1", "patient-uuid", "Ana", "Torres");
        // Una vez al obtener el hold (HELD) y otra despues de confirmar (WAITING_FOR_PHONE)
        verify(reservationRepository, times(2)).save(any(Reservation.class));
    }

    @Test
    void slotNoLongerAvailableDoesNotCreateHold() {
        when(getAvailabilityUseCase.getAvailability(15L, MONDAY, MONDAY)).thenReturn(List.of());

        assertThatThrownBy(() -> useCase.startReservation(command)).isInstanceOf(SlotNotAvailableException.class);
        verify(holdPort, never()).createHold(any(), any(), any(), anyString());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void slotTakenByAnotherHoldIsConflict() {
        slotIsFree();
        when(holdPort.createHold(any(), any(), any(), anyString())).thenThrow(
            new CatedraRejectedException(409, "SLOT_ALREADY_HELD", "Slot already held")
        );

        assertThatThrownBy(() -> useCase.startReservation(command)).isInstanceOf(SlotNotAvailableException.class);
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void otherHoldRejectionKeepsTheCode() {
        slotIsFree();
        when(holdPort.createHold(any(), any(), any(), anyString())).thenThrow(new CatedraRejectedException(400, "INVALID_SLOT", null));

        assertThatThrownBy(() -> useCase.startReservation(command))
            .isInstanceOf(ReservationRejectedException.class)
            .extracting("code")
            .isEqualTo("INVALID_SLOT");
    }

    @Test
    void expiredHoldAtConfirmationClosesTheProcess() {
        slotIsFree();
        holdIsGranted();
        doThrow(new CatedraRejectedException(404, "HOLD_EXPIRED", null)).when(holdPort).confirmHold(any(), any(), any(), any());

        Reservation reservation = useCase.startReservation(command);

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(reservation.getStatusReason()).isEqualTo("HOLD_EXPIRED");
    }

    @Test
    void confirmationTimeoutLeavesProcessHeld() {
        slotIsFree();
        holdIsGranted();
        doThrow(new ExternalServiceUnavailableException("la catedra", new RuntimeException("timeout")))
            .when(holdPort)
            .confirmHold(any(), any(), any(), any());

        Reservation reservation = useCase.startReservation(command);

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.HELD);
    }

    @Test
    void alreadyConfirmedIsTreatedAsSuccess() {
        slotIsFree();
        holdIsGranted();
        doThrow(new CatedraRejectedException(409, "RESERVATION_PROCESS_ALREADY_CONFIRMED", null))
            .when(holdPort)
            .confirmHold(any(), any(), any(), any());

        assertThat(useCase.startReservation(command).getStatus()).isEqualTo(ReservationStatus.WAITING_FOR_PHONE);
    }
}
