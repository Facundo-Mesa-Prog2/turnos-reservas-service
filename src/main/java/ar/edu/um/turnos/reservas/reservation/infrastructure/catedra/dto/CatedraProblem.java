package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Cuerpo problem+json de los errores de la catedra. Se decide por status y code, nunca por detail. */
@Getter
@Setter
@NoArgsConstructor
public class CatedraProblem {

    private Integer status;
    private String code;
    private String detail;
}
