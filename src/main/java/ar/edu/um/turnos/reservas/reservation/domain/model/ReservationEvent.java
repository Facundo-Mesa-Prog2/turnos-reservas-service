package ar.edu.um.turnos.reservas.reservation.domain.model;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Un evento del proceso de reserva recibido de la catedra. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationEvent {

    private String eventId;
    private ReservationEventType type;
    private String rawEventType;
    private String reservationProcessId;
    private String reason;
    private Long catedraReservationId;
    private Instant occurredAt;
}
