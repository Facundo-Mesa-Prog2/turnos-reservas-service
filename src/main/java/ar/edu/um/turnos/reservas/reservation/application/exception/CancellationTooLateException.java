package ar.edu.um.turnos.reservas.reservation.application.exception;

import java.time.Duration;

public class CancellationTooLateException extends RuntimeException {

    public CancellationTooLateException(Duration minimumAdvance) {
        super("La reserva solo puede cancelarse con al menos " + minimumAdvance.toMinutes() + " minutos de anticipacion.");
    }
}
