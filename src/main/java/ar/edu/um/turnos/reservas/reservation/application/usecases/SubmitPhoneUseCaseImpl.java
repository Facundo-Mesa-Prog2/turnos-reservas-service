package ar.edu.um.turnos.reservas.reservation.application.usecases;

import ar.edu.um.turnos.reservas.reservation.application.exception.InvalidPhoneNumberException;
import ar.edu.um.turnos.reservas.reservation.application.exception.PhoneNotExpectedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationAccessDeniedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationNotFoundException;
import ar.edu.um.turnos.reservas.reservation.application.service.ReservationStateService;
import ar.edu.um.turnos.reservas.reservation.domain.model.PhoneNumber;
import ar.edu.um.turnos.reservas.reservation.domain.model.PhoneSubmission;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.SubmitPhoneUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.PhoneSubmissionPort;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** CU-8, paso 5: el usuario informa su telefono y se publica por Kafka hacia la catedra. */
@Component
@RequiredArgsConstructor
public class SubmitPhoneUseCaseImpl implements SubmitPhoneUseCase {

    private static final Set<ReservationStatus> WAITING_PHONE = Set.of(
        ReservationStatus.WAITING_FOR_PHONE,
        ReservationStatus.PHONE_REJECTED
    );

    private final ReservationRepository reservationRepository;
    private final PhoneSubmissionPort phoneSubmissionPort;
    private final ReservationStateService reservationStateService;
    private final Clock clock;

    @Override
    public Reservation submitPhone(String reservationProcessId, String userLogin, String rawPhoneNumber) {
        Reservation reservation = reservationRepository
            .findByReservationProcessId(reservationProcessId)
            .orElseThrow(() -> new ReservationNotFoundException(reservationProcessId));
        if (!reservation.belongsTo(userLogin)) {
            throw new ReservationAccessDeniedException();
        }
        String phoneNumber = PhoneNumber.normalize(rawPhoneNumber).orElseThrow(InvalidPhoneNumberException::new);
        Instant now = clock.instant();
        ensurePhoneIsExpected(reservation, now);

        // Cada envio es un evento nuevo, con eventId propio: un reintento despues de un rechazo
        // no es un duplicado del envio anterior (anexo 15.7).
        phoneSubmissionPort.publish(
            PhoneSubmission.builder()
                .eventId("phone-submitted-" + UUID.randomUUID())
                .reservationProcessId(reservation.getReservationProcessId())
                .holdId(reservation.getHoldId())
                .requestEventId(reservation.getRequestEventId())
                .phoneNumber(phoneNumber)
                .occurredAt(now)
                .build()
        );

        // Recien con la publicacion confirmada se cambia el estado local.
        return reservationStateService.markPhoneSubmitted(reservationProcessId, now);
    }

    private void ensurePhoneIsExpected(Reservation reservation, Instant now) {
        if (!WAITING_PHONE.contains(reservation.getStatus())) {
            throw new PhoneNotExpectedException("El proceso no espera un telefono: su estado es " + reservation.getStatus() + ".");
        }
        if (reservation.getRequestEventId() == null) {
            throw new PhoneNotExpectedException("La catedra todavia no pidio el telefono. Intente nuevamente en unos segundos.");
        }
        if (reservation.getExpiresAt() != null && !now.isBefore(reservation.getExpiresAt())) {
            throw new PhoneNotExpectedException("El proceso de reserva vencio.");
        }
    }
}
