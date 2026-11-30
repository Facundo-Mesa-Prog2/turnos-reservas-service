package ar.edu.um.turnos.reservas.reservation.domain.ports.out;

import ar.edu.um.turnos.reservas.reservation.domain.model.PhoneSubmission;

/** Publica el telefono hacia la catedra. Si no puede confirmar la publicacion, lanza ExternalServiceUnavailableException. */
public interface PhoneSubmissionPort {
    void publish(PhoneSubmission submission);
}
