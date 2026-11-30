package ar.edu.um.turnos.reservas.reservation.domain.model;

/** Eventos que publica la catedra en el topic de acciones (anexo, secciones 15.4 a 15.10). */
public enum ReservationEventType {
    ADDITIONAL_INFORMATION_REQUESTED,
    APPOINTMENT_CONFIRMED,
    ADDITIONAL_INFORMATION_REJECTED,
    APPOINTMENT_PROCESS_EXPIRED,
    APPOINTMENT_PROCESS_INVALID,
    APPOINTMENT_CANCELLED,
    /** Un tipo que este servicio no conoce: se registra y se ignora (contrato v1 admite agregados). */
    UNKNOWN;

    public static ReservationEventType fromEventType(String eventType) {
        if (eventType == null) {
            return UNKNOWN;
        }
        return switch (eventType) {
            case "AdditionalInformationRequested" -> ADDITIONAL_INFORMATION_REQUESTED;
            case "AppointmentConfirmed" -> APPOINTMENT_CONFIRMED;
            case "AdditionalInformationRejected" -> ADDITIONAL_INFORMATION_REJECTED;
            case "AppointmentProcessExpired" -> APPOINTMENT_PROCESS_EXPIRED;
            case "AppointmentProcessInvalid" -> APPOINTMENT_PROCESS_INVALID;
            case "AppointmentCancelled" -> APPOINTMENT_CANCELLED;
            default -> UNKNOWN;
        };
    }
}
