package ar.edu.um.turnos.reservas.reservation.domain.model;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Lo que devuelve la catedra al otorgar un hold: identifica el proceso de reserva. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HoldGrant {

    private String holdId;
    private String reservationProcessId;
    private Instant expiresAt;
}
