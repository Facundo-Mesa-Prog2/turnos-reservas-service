package ar.edu.um.turnos.reservas.reservation.application.exception;

public class SlotNotAvailableException extends RuntimeException {

    public SlotNotAvailableException() {
        super("El turno elegido ya no esta disponible. Elija otro horario.");
    }
}
