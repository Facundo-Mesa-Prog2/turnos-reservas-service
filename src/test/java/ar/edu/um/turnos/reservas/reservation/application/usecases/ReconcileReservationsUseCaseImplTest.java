package ar.edu.um.turnos.reservas.reservation.application.usecases;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.reservation.application.service.ReservationStateService;
import ar.edu.um.turnos.reservas.reservation.domain.model.RecoveryReport;
import ar.edu.um.turnos.reservas.reservation.domain.model.RemoteAppointment;
import ar.edu.um.turnos.reservas.reservation.domain.model.RemoteAppointmentStatus;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.AppointmentLookupPort;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReconcileReservationsUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private AppointmentLookupPort appointmentLookupPort;

    @Mock
    private ReservationStateService reservationStateService;

    private ReconcileReservationsUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new ReconcileReservationsUseCaseImpl(
            reservationRepository,
            appointmentLookupPort,
            reservationStateService,
            Clock.fixed(NOW, ZoneOffset.UTC),
            Duration.ofMinutes(1)
        );
    }

    private static Reservation pending(String processId, String patientId, ReservationStatus status) {
        return Reservation.builder()
            .reservationProcessId(processId)
            .externalPatientId(patientId)
            .status(status)
            .expiresAt(NOW.plusSeconds(300))
            .build();
    }

    private static RemoteAppointment remote(String processId, RemoteAppointmentStatus status) {
        return RemoteAppointment.builder().reservationProcessId(processId).reservationId(8251L).status(status).build();
    }

    @Test
    void nothingPendingMeansNoCallsToTheCatedra() {
        when(reservationRepository.findUnfinished()).thenReturn(List.of());

        RecoveryReport report = useCase.reconcilePending();

        assertThat(report.getChecked()).isZero();
        verify(appointmentLookupPort, never()).findByExternalPatientId(any());
    }

    @Test
    void queriesTheCatedraOncePerPatient() {
        when(reservationRepository.findUnfinished()).thenReturn(
            List.of(pending("p-1", "patient-ana", ReservationStatus.PHONE_SUBMITTED), pending("p-2", "patient-ana", ReservationStatus.HELD))
        );
        when(appointmentLookupPort.findByExternalPatientId("patient-ana")).thenReturn(List.of());

        useCase.reconcilePending();

        verify(appointmentLookupPort, times(1)).findByExternalPatientId("patient-ana");
    }

    @Test
    void appliesTheLostConfirmation() {
        when(reservationRepository.findUnfinished()).thenReturn(List.of(pending("p-1", "patient-ana", ReservationStatus.PHONE_SUBMITTED)));
        when(appointmentLookupPort.findByExternalPatientId("patient-ana")).thenReturn(
            List.of(remote("p-1", RemoteAppointmentStatus.CONFIRMED))
        );
        when(reservationStateService.applyRecovery(eq("p-1"), any(), eq(NOW))).thenReturn(true);

        RecoveryReport report = useCase.reconcilePending();

        verify(reservationStateService).applyRecovery(
            eq("p-1"),
            argThat(action -> action.getTarget() == ReservationStatus.CONFIRMED && action.getCatedraReservationId() == 8251L),
            eq(NOW)
        );
        assertThat(report.getUpdated()).isEqualTo(1);
    }

    @Test
    void processWithNothingToChangeIsNotTouched() {
        // Hold vigente que la catedra todavia no lista: puede estar en pleno confirm.
        when(reservationRepository.findUnfinished()).thenReturn(List.of(pending("p-1", "patient-ana", ReservationStatus.HELD)));
        when(appointmentLookupPort.findByExternalPatientId("patient-ana")).thenReturn(List.of());

        RecoveryReport report = useCase.reconcilePending();

        verify(reservationStateService, never()).applyRecovery(any(), any(), any());
        assertThat(report.getUpdated()).isZero();
    }

    @Test
    void catedraDownLeavesEverythingAsIsAndCountsItAsUnresolved() {
        Reservation expiredLocally = Reservation.builder()
            .reservationProcessId("p-1")
            .externalPatientId("patient-ana")
            .status(ReservationStatus.PHONE_SUBMITTED)
            .expiresAt(NOW.minusSeconds(3600))
            .build();
        when(reservationRepository.findUnfinished()).thenReturn(List.of(expiredLocally));
        when(appointmentLookupPort.findByExternalPatientId("patient-ana")).thenThrow(
            new ExternalServiceUnavailableException("la catedra", new RuntimeException("timeout"))
        );

        RecoveryReport report = useCase.reconcilePending();

        // Aunque vencio, sin consultar no se cierra: pudo haberse confirmado antes de vencer (anexo 18.4).
        verify(reservationStateService, never()).applyRecovery(any(), any(), any());
        assertThat(report.getUnresolved()).isEqualTo(1);
    }

    @Test
    void onePatientFailingDoesNotStopTheOthers() {
        when(reservationRepository.findUnfinished()).thenReturn(
            List.of(
                pending("p-ana", "patient-ana", ReservationStatus.PHONE_SUBMITTED),
                pending("p-juan", "patient-juan", ReservationStatus.PHONE_SUBMITTED)
            )
        );
        when(appointmentLookupPort.findByExternalPatientId("patient-ana")).thenThrow(
            new ExternalServiceUnavailableException("la catedra", new RuntimeException("timeout"))
        );
        when(appointmentLookupPort.findByExternalPatientId("patient-juan")).thenReturn(
            List.of(remote("p-juan", RemoteAppointmentStatus.CONFIRMED))
        );
        when(reservationStateService.applyRecovery(eq("p-juan"), any(), eq(NOW))).thenReturn(true);

        RecoveryReport report = useCase.reconcilePending();

        assertThat(report.getChecked()).isEqualTo(2);
        assertThat(report.getUpdated()).isEqualTo(1);
        assertThat(report.getUnresolved()).isEqualTo(1);
    }
}
