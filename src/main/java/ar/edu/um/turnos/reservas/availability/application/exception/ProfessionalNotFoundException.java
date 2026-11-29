package ar.edu.um.turnos.reservas.availability.application.exception;

public class ProfessionalNotFoundException extends RuntimeException {

    public ProfessionalNotFoundException(Long professionalId) {
        super("No existe un profesional habilitado con id " + professionalId);
    }
}
