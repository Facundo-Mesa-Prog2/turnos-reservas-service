package ar.edu.um.turnos.reservas.reservation.domain.model;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Respuesta al pedido de telefono de la catedra (evento AdditionalInformationSubmitted). */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhoneSubmission {

    private String eventId;
    private String reservationProcessId;
    private String holdId;
    private String requestEventId;
    private String phoneNumber;
    private Instant occurredAt;
}
