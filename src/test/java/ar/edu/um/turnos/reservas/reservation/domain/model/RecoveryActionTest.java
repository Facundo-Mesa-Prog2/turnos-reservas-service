package ar.edu.um.turnos.reservas.reservation.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RecoveryActionTest {

    private static final Instant EXPIRES_AT = Instant.parse("2026-12-01T12:10:00Z");
    private static final Instant BEFORE_EXPIRATION = EXPIRES_AT.minusSeconds(60);
    private static final Duration GRACE = Duration.ofMinutes(1);

    private static Reservation local(ReservationStatus status) {
        return Reservation.builder().reservationProcessId("process-1").status(status).expiresAt(EXPIRES_AT).build();
    }

    private static Optional<RemoteAppointment> remote(RemoteAppointmentStatus status) {
        return Optional.of(RemoteAppointment.builder().reservationProcessId("process-1").reservationId(8251L).status(status).build());
    }

    @Test
    void lostConfirmationIsRecoveredWithTheCatedraReservationId() {
        RecoveryAction action = RecoveryAction.decide(
            local(ReservationStatus.PHONE_SUBMITTED),
            remote(RemoteAppointmentStatus.CONFIRMED),
            BEFORE_EXPIRATION,
            GRACE
        ).orElseThrow();

        assertThat(action.getTarget()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(action.getCatedraReservationId()).isEqualTo(8251L);
    }

    @Test
    void confirmThatTimedOutButWorkedMovesToWaitingForPhone() {
        RecoveryAction action = RecoveryAction.decide(
            local(ReservationStatus.HELD),
            remote(RemoteAppointmentStatus.PHONE_PENDING),
            BEFORE_EXPIRATION,
            GRACE
        ).orElseThrow();

        assertThat(action.getTarget()).isEqualTo(ReservationStatus.WAITING_FOR_PHONE);
    }

    @Test
    void phonePendingDoesNotChangeAProcessThatAlreadyAdvanced() {
        assertThat(
            RecoveryAction.decide(
                local(ReservationStatus.PHONE_SUBMITTED),
                remote(RemoteAppointmentStatus.PHONE_PENDING),
                BEFORE_EXPIRATION,
                GRACE
            )
        ).isEmpty();
    }

    @Test
    void failedAfterExpirationIsExpired() {
        RecoveryAction action = RecoveryAction.decide(
            local(ReservationStatus.PHONE_SUBMITTED),
            remote(RemoteAppointmentStatus.FAILED),
            EXPIRES_AT.plusSeconds(1),
            GRACE
        ).orElseThrow();

        assertThat(action.getTarget()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(action.getReason()).isEqualTo(RecoveryAction.RECOVERED_EXPIRED);
    }

    @Test
    void failedBeforeExpirationIsInvalid() {
        RecoveryAction action = RecoveryAction.decide(
            local(ReservationStatus.WAITING_FOR_PHONE),
            remote(RemoteAppointmentStatus.FAILED),
            BEFORE_EXPIRATION,
            GRACE
        ).orElseThrow();

        assertThat(action.getTarget()).isEqualTo(ReservationStatus.INVALID);
    }

    @Test
    void holdUnknownToTheCatedraExpiresOnlyAfterTheGracePeriod() {
        Reservation held = local(ReservationStatus.HELD);

        assertThat(RecoveryAction.decide(held, Optional.empty(), EXPIRES_AT.plusSeconds(30), GRACE)).isEmpty();
        assertThat(RecoveryAction.decide(held, Optional.empty(), EXPIRES_AT.plus(GRACE), GRACE))
            .map(RecoveryAction::getTarget)
            .contains(ReservationStatus.EXPIRED);
    }

    @Test
    void holdStillValidAndUnknownToTheCatedraIsLeftAlone() {
        assertThat(RecoveryAction.decide(local(ReservationStatus.HELD), Optional.empty(), BEFORE_EXPIRATION, GRACE)).isEmpty();
    }

    @Test
    void finishedProcessesAreNeverReopened() {
        for (ReservationStatus finished : new ReservationStatus[] {
            ReservationStatus.CONFIRMED,
            ReservationStatus.CANCELLED,
            ReservationStatus.EXPIRED,
            ReservationStatus.INVALID,
        }) {
            assertThat(RecoveryAction.decide(local(finished), remote(RemoteAppointmentStatus.PHONE_PENDING), BEFORE_EXPIRATION, GRACE))
                .as(finished.name())
                .isEmpty();
        }
    }
}
