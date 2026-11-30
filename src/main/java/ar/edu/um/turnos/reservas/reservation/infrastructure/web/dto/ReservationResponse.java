package ar.edu.um.turnos.reservas.reservation.infrastructure.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Lo que ve la app de un proceso de reserva. No incluye holdId, externalPatientId
 * ni requestEventId: son detalles de la integracion con la catedra.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationResponse {

    private String reservationProcessId;
    private String status;
    private String statusReason;
    private Long professionalId;
    private LocalDate date;
    private String startTime;
    private Instant expiresAt;
}
