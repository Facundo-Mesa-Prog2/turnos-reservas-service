package ar.edu.um.turnos.reservas.availability.application.exception;

public class InvalidAvailabilityRangeException extends RuntimeException {

    public InvalidAvailabilityRangeException(String message) {
        super(message);
    }
}
