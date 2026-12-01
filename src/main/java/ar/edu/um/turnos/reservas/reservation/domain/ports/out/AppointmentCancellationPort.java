package ar.edu.um.turnos.reservas.reservation.domain.ports.out;

/**
 * Cancelacion en la catedra (anexo, seccion 12). Es sincronica: si no lanza excepcion, la reserva
 * quedo CANCELLED. Rechazo funcional: CatedraRejectedException; sin respuesta: ExternalServiceUnavailableException.
 */
public interface AppointmentCancellationPort {
    void cancel(String reservationProcessId, String reason);
}
