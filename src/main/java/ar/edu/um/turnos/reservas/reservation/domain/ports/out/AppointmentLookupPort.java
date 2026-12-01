package ar.edu.um.turnos.reservas.reservation.domain.ports.out;

import ar.edu.um.turnos.reservas.reservation.domain.model.RemoteAppointment;
import java.util.List;

/**
 * Consulta de reservas en la catedra (anexo, seccion 11). Sin respuesta lanza
 * ExternalServiceUnavailableException; un 4xx, CatedraRejectedException.
 */
public interface AppointmentLookupPort {
    List<RemoteAppointment> findByExternalPatientId(String externalPatientId);
}
