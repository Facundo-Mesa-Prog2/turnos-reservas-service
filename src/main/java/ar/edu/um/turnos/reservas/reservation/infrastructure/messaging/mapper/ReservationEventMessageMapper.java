package ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.mapper;

import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationEvent;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationEventType;
import ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.dto.ReservationEventMessage;
import org.springframework.stereotype.Component;

@Component
public class ReservationEventMessageMapper {

    public ReservationEvent toDomain(ReservationEventMessage message) {
        return ReservationEvent.builder()
            .eventId(message.getEventId())
            .type(ReservationEventType.fromEventType(message.getEventType()))
            .rawEventType(message.getEventType())
            .reservationProcessId(message.getReservationProcessId())
            .reason(message.getReason())
            .catedraReservationId(message.getReservationId())
            .occurredAt(message.getOccurredAt())
            .build();
    }
}
