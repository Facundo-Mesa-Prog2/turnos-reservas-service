package ar.edu.um.turnos.reservas.reservation.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.um.turnos.reservas.reservation.domain.model.PhoneSubmission;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationEvent;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationEventType;
import ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.dto.ReservationEventMessage;
import ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.mapper.ReservationEventMessageMapper;
import ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.publisher.KafkaPhoneSubmissionPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.kafka.core.KafkaTemplate;

/**
 * Contrato de los mensajes de Kafka contra los ejemplos del anexo de integracion (seccion 15).
 * Los JSON de abajo son los del anexo: si un cambio en los DTO rompe el formato, falla aca y no
 * contra la catedra.
 */
class KafkaMessageContractTest {

    /** Misma configuracion base que el ObjectMapper de Spring Boot (fechas ISO, java.time). */
    private final ObjectMapper objectMapper = Jackson2ObjectMapperBuilder.json().build();

    private final ReservationEventMessageMapper mapper = new ReservationEventMessageMapper();

    private static final String PHONE_TOPIC = "catedra.turnos.telefono.proyecto-juan-perez";

    /** Anexo 15.5, AdditionalInformationSubmitted. */
    private static final String ANNEX_PHONE_SUBMITTED =
        """
        {
          "eventId": "phone-submitted-b91e",
          "eventType": "AdditionalInformationSubmitted",
          "groupId": "proyecto-juan-perez",
          "reservationProcessId": "process-a92b47d0",
          "holdId": "hold-6c0c2f41",
          "requestEventId": "request-event-8a31",
          "information": { "phoneNumber": "+5492615551234" },
          "occurredAt": "2026-09-10T14:36:00Z",
          "schemaVersion": 1
        }
        """;

    private ReservationEvent read(String json) throws Exception {
        return mapper.toDomain(objectMapper.readValue(json, ReservationEventMessage.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishedPhoneMessageIsExactlyTheAnnexOne() throws Exception {
        KafkaTemplate<String, String> template = mock(KafkaTemplate.class);
        when(template.send(anyString(), anyString(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
        KafkaPhoneSubmissionPublisher publisher = new KafkaPhoneSubmissionPublisher(
            template,
            objectMapper,
            PHONE_TOPIC,
            "proyecto-juan-perez"
        );

        publisher.publish(
            PhoneSubmission.builder()
                .eventId("phone-submitted-b91e")
                .reservationProcessId("process-a92b47d0")
                .holdId("hold-6c0c2f41")
                .requestEventId("request-event-8a31")
                .phoneNumber("+5492615551234")
                .occurredAt(Instant.parse("2026-09-10T14:36:00Z"))
                .build()
        );

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(template).send(eq(PHONE_TOPIC), key.capture(), json.capture());
        // La message key debe ser el reservationProcessId (anexo 15.5).
        assertThat(key.getValue()).isEqualTo("process-a92b47d0");
        // Igualdad de arboles JSON: mismos campos, mismos valores y tipos, ni uno de mas ni de menos.
        assertThat(objectMapper.readTree(json.getValue())).isEqualTo(objectMapper.readTree(ANNEX_PHONE_SUBMITTED));
    }

    @Test
    void readsAdditionalInformationRequested() throws Exception {
        ReservationEvent event = read(
            """
            {
              "eventId": "request-event-8a31",
              "eventType": "AdditionalInformationRequested",
              "reservationProcessId": "process-a92b47d0",
              "holdId": "hold-6c0c2f41",
              "requiredField": "PHONE_NUMBER",
              "message": "Ingrese un numero de telefono para continuar.",
              "expiresAt": "2026-09-10T14:44:50Z",
              "occurredAt": "2026-09-10T14:35:10Z",
              "schemaVersion": 1
            }
            """
        );

        assertThat(event.getType()).isEqualTo(ReservationEventType.ADDITIONAL_INFORMATION_REQUESTED);
        // El eventId es el que despues se manda como requestEventId en el telefono.
        assertThat(event.getEventId()).isEqualTo("request-event-8a31");
        assertThat(event.getReservationProcessId()).isEqualTo("process-a92b47d0");
        assertThat(event.getOccurredAt()).isEqualTo(Instant.parse("2026-09-10T14:35:10Z"));
    }

    @Test
    void readsAppointmentConfirmedWithItsReservationId() throws Exception {
        ReservationEvent event = read(
            """
            {
              "eventId": "confirmation-event-7d10",
              "eventType": "AppointmentConfirmed",
              "groupId": "proyecto-juan-perez",
              "reservationProcessId": "process-a92b47d0",
              "holdId": "hold-6c0c2f41",
              "requestEventId": "request-event-8a31",
              "reservationId": 8251,
              "professionalId": 15,
              "date": "2026-09-14",
              "startTime": "09:30",
              "status": "CONFIRMED",
              "occurredAt": "2026-09-10T14:36:01Z",
              "schemaVersion": 1
            }
            """
        );

        assertThat(event.getType()).isEqualTo(ReservationEventType.APPOINTMENT_CONFIRMED);
        assertThat(event.getCatedraReservationId()).isEqualTo(8251L);
    }

    @Test
    void readsTheReasonOfRejectionsExpirationsAndInvalidProcesses() throws Exception {
        String template =
            """
            {
              "eventId": "%s",
              "eventType": "%s",
              "groupId": "proyecto-juan-perez",
              "reservationProcessId": "process-a92b47d0",
              "holdId": "hold-6c0c2f41",
              "requestEventId": "request-event-8a31",
              "reason": "%s",
              "message": "El telefono ingresado no es valido.",
              "expiresAt": "2026-09-10T14:44:50Z",
              "occurredAt": "2026-09-10T14:36:01Z",
              "schemaVersion": 1
            }
            """;

        ReservationEvent rejected = read(
            template.formatted("rejection-event-7d11", "AdditionalInformationRejected", "INVALID_PHONE_NUMBER")
        );
        ReservationEvent expired = read(template.formatted("process-event-7d12", "AppointmentProcessExpired", "HOLD_EXPIRED"));
        ReservationEvent invalid = read(template.formatted("process-event-7d13", "AppointmentProcessInvalid", "REQUEST_EVENT_MISMATCH"));

        assertThat(rejected.getType()).isEqualTo(ReservationEventType.ADDITIONAL_INFORMATION_REJECTED);
        assertThat(rejected.getReason()).isEqualTo("INVALID_PHONE_NUMBER");
        assertThat(expired.getType()).isEqualTo(ReservationEventType.APPOINTMENT_PROCESS_EXPIRED);
        assertThat(expired.getReason()).isEqualTo("HOLD_EXPIRED");
        assertThat(invalid.getType()).isEqualTo(ReservationEventType.APPOINTMENT_PROCESS_INVALID);
        assertThat(invalid.getReason()).isEqualTo("REQUEST_EVENT_MISMATCH");
    }

    @Test
    void readsAppointmentCancelledWithNullReason() throws Exception {
        ReservationEvent event = read(
            """
            {
              "eventId": "cancellation-event-7d14",
              "eventType": "AppointmentCancelled",
              "groupId": "proyecto-juan-perez",
              "reservationProcessId": "process-a92b47d0",
              "holdId": "hold-6c0c2f41",
              "requestEventId": "request-event-8a31",
              "reservationId": 8251,
              "professionalId": 15,
              "date": "2026-09-14",
              "startTime": "09:30",
              "status": "CANCELLED",
              "reason": null,
              "occurredAt": "2026-09-11T15:10:00Z",
              "schemaVersion": 1
            }
            """
        );

        assertThat(event.getType()).isEqualTo(ReservationEventType.APPOINTMENT_CANCELLED);
        assertThat(event.getReason()).isNull();
    }

    @Test
    void newFieldsAndUnknownEventTypesDoNotBreakTheConsumer() throws Exception {
        // El contrato v1 puede agregar campos opcionales: el consumidor no debe fallar.
        ReservationEvent event = read(
            """
            {
              "eventId": "future-event-1",
              "eventType": "SomethingNew",
              "reservationProcessId": "process-a92b47d0",
              "campoNuevo": { "anidado": [1, 2, 3] },
              "occurredAt": "2026-09-10T14:36:01Z",
              "schemaVersion": 1
            }
            """
        );

        assertThat(event.getType()).isEqualTo(ReservationEventType.UNKNOWN);
        assertThat(event.getRawEventType()).isEqualTo("SomethingNew");
    }
}
