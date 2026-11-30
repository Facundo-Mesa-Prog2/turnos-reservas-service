package ar.edu.um.turnos.reservas.reservation.application.exception;

public class ReservationNotFoundException extends RuntimeException {

    public ReservationNotFoundException(String reservationProcessId) {
        super("No existe el proceso de reserva " + reservationProcessId);
    }
}
