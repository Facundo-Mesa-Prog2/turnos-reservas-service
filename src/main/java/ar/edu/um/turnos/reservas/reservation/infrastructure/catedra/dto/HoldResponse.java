package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class HoldResponse {

    private String holdId;
    private String reservationProcessId;
    private String status;
    private Instant expiresAt;
}
