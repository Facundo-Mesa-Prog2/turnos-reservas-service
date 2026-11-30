package ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** AdditionalInformationSubmitted (anexo 15.5). Todos los campos son obligatorios. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhoneSubmittedMessage {

    public static final String EVENT_TYPE = "AdditionalInformationSubmitted";
    public static final int SCHEMA_VERSION = 1;

    private String eventId;
    private String eventType;
    private String groupId;
    private String reservationProcessId;
    private String holdId;
    private String requestEventId;
    private Information information;
    private String occurredAt;
    private Integer schemaVersion;

    @Getter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Information {

        private String phoneNumber;
    }
}
