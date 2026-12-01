package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Cuerpo opcional de POST /api/appointments/{id}/cancel: reason admite hasta 500 caracteres. */
@Getter
@AllArgsConstructor
public class CancelRequest {

    private String reason;
}
