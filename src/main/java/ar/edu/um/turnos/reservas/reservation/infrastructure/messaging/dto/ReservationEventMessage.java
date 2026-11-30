package ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Union de los campos de todos los eventos del topic de acciones.
 * Los campos desconocidos se ignoran: el contrato v1 puede agregar campos opcionales (anexo 15.1).
 */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReservationEventMessage {

    private String eventId;
    private String eventType;
    private String reservationProcessId;
    private String holdId;
    private String requestEventId;
    private String reason;
    private Long reservationId;
    private Instant occurredAt;
    private Integer schemaVersion;
}
