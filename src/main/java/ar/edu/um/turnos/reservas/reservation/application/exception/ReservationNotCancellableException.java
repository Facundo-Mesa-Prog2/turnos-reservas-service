package ar.edu.um.turnos.reservas.reservation.application.exception;

public class ReservationNotCancellableException extends RuntimeException {

    public ReservationNotCancellableException(String message) {
        super(message);
    }
}
