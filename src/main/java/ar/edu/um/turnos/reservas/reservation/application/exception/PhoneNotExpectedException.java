package ar.edu.um.turnos.reservas.reservation.application.exception;

/** El proceso no esta esperando un telefono (todavia no se pidio, ya termino o vencio). */
public class PhoneNotExpectedException extends RuntimeException {

    public PhoneNotExpectedException(String message) {
        super(message);
    }
}
