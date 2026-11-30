package ar.edu.um.turnos.reservas.reservation.application.exception;

import lombok.Getter;

/** La reserva no puede iniciarse por un motivo funcional que el usuario puede corregir. */
@Getter
public class ReservationRejectedException extends RuntimeException {

    private final String code;

    public ReservationRejectedException(String code) {
        super("No se pudo iniciar la reserva: " + code);
        this.code = code;
    }
}
