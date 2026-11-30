package ar.edu.um.turnos.reservas.reservation.application.exception;

public class ReservationAccessDeniedException extends RuntimeException {

    public ReservationAccessDeniedException() {
        super("La reserva pertenece a otro usuario");
    }
}
