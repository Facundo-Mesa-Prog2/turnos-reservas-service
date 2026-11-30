package ar.edu.um.turnos.reservas.reservation.domain.ports.out;

import ar.edu.um.turnos.reservas.reservation.domain.model.HoldGrant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Operaciones de hold en la catedra.
 * Ante un rechazo funcional lanzan CatedraRejectedException (con el code del anexo);
 * ante un problema de comunicacion, ExternalServiceUnavailableException.
 */
public interface AppointmentHoldPort {
    HoldGrant createHold(Long professionalId, LocalDate date, LocalTime startTime, String externalPatientId);

    void confirmHold(String holdId, String externalPatientId, String patientFirstName, String patientLastName);
}
