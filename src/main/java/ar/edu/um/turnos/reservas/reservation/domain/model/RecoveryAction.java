package ar.edu.um.turnos.reservas.reservation.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Que hacer con un proceso local que no termino, segun lo que informa la catedra.
 * Es logica pura de negocio: no consulta nada, solo decide. Por eso vive en el dominio y se
 * prueba sin Spring ni mocks.
 */
@Getter
@AllArgsConstructor
public class RecoveryAction {

    public static final String RECOVERED_EXPIRED = "RECOVERED_HOLD_EXPIRED";
    public static final String RECOVERED_FAILED = "RECOVERED_FAILED";
    public static final String RECOVERED_CANCELLED = "RECOVERED_CANCELLED_IN_CATEDRA";

    private ReservationStatus target;
    private String reason;
    private Long catedraReservationId;

    /**
     * @param remote lo que devolvio la catedra para este proceso; vacio si no lo tiene
     * @param grace margen despues de expiresAt antes de darlo por vencido sin registro remoto,
     *     para no adelantarse al evento AppointmentProcessExpired que la catedra publica apenas despues
     */
    public static Optional<RecoveryAction> decide(Reservation local, Optional<RemoteAppointment> remote, Instant now, Duration grace) {
        if (local.getStatus().isProcessFinished()) {
            // Un estado final nunca se reabre (anexo 18.3).
            return Optional.empty();
        }
        if (remote.isPresent()) {
            return fromRemote(local, remote.orElseThrow(), now);
        }
        // La catedra solo lista el proceso despues del confirm: si no lo tiene y el hold vencio,
        // el confirm nunca llego (por ejemplo, un timeout) y el hold ya no existe.
        if (expired(local, now, grace)) {
            return Optional.of(new RecoveryAction(ReservationStatus.EXPIRED, RECOVERED_EXPIRED, null));
        }
        return Optional.empty();
    }

    private static Optional<RecoveryAction> fromRemote(Reservation local, RemoteAppointment remote, Instant now) {
        return switch (remote.getStatus()) {
            case CONFIRMED -> Optional.of(new RecoveryAction(ReservationStatus.CONFIRMED, null, remote.getReservationId()));
            case FAILED -> expired(local, now, Duration.ZERO)
                ? Optional.of(new RecoveryAction(ReservationStatus.EXPIRED, RECOVERED_EXPIRED, null))
                : Optional.of(new RecoveryAction(ReservationStatus.INVALID, RECOVERED_FAILED, null));
            // Solo se cancela una reserva confirmada; si localmente no llego a CONFIRMED, el proceso
            // quedo inconsistente y se cierra como invalido.
            case CANCELLED -> Optional.of(new RecoveryAction(ReservationStatus.INVALID, RECOVERED_CANCELLED, null));
            // El confirm habia funcionado aunque no recibimos la respuesta: se avanza a esperar el
            // telefono. El pedido (con su requestEventId) llega igual por Kafka.
            case PHONE_PENDING -> local.getStatus() == ReservationStatus.HELD
                ? Optional.of(new RecoveryAction(ReservationStatus.WAITING_FOR_PHONE, null, null))
                : Optional.empty();
        };
    }

    private static boolean expired(Reservation local, Instant now, Duration grace) {
        return local.getExpiresAt() != null && !now.isBefore(local.getExpiresAt().plus(grace));
    }
}
