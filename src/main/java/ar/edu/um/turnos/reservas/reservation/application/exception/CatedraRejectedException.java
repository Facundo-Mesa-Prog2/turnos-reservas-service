package ar.edu.um.turnos.reservas.reservation.application.exception;

import lombok.Getter;

/** La catedra rechazo la operacion con un code funcional del anexo (seccion 13.1). */
@Getter
public class CatedraRejectedException extends RuntimeException {

    private final int httpStatus;
    private final String code;

    public CatedraRejectedException(int httpStatus, String code, String detail) {
        super("La catedra rechazo la operacion: " + code + (detail == null ? "" : " - " + detail));
        this.httpStatus = httpStatus;
        this.code = code;
    }
}
