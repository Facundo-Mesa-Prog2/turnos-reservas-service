package ar.edu.um.turnos.reservas.reservation.domain.model;

/** Estados de una reserva tal como los informa la catedra en GET /api/appointments (anexo, seccion 11). */
public enum RemoteAppointmentStatus {
    PHONE_PENDING,
    CONFIRMED,
    CANCELLED,
    FAILED,
}
