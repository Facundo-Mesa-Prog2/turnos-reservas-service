package ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.publisher;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.reservation.domain.model.PhoneSubmission;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.PhoneSubmissionPort;
import ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.dto.PhoneSubmittedMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Adaptador de salida: publica el telefono en el topic de la catedra. */
@Component
public class KafkaPhoneSubmissionPublisher implements PhoneSubmissionPort {

    private static final long SEND_TIMEOUT_SECONDS = 10;

    private final KafkaTemplate<String, String> reservationKafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String phoneTopic;
    private final String groupId;

    public KafkaPhoneSubmissionPublisher(
        KafkaTemplate<String, String> reservationKafkaTemplate,
        ObjectMapper objectMapper,
        @Value("${catedra.kafka.phone-topic}") String phoneTopic,
        @Value("${catedra.group-id}") String groupId
    ) {
        this.reservationKafkaTemplate = reservationKafkaTemplate;
        this.objectMapper = objectMapper;
        this.phoneTopic = phoneTopic;
        this.groupId = groupId;
    }

    @Override
    public void publish(PhoneSubmission submission) {
        PhoneSubmittedMessage message = PhoneSubmittedMessage.builder()
            .eventId(submission.getEventId())
            .eventType(PhoneSubmittedMessage.EVENT_TYPE)
            .groupId(groupId)
            .reservationProcessId(submission.getReservationProcessId())
            .holdId(submission.getHoldId())
            .requestEventId(submission.getRequestEventId())
            .information(new PhoneSubmittedMessage.Information(submission.getPhoneNumber()))
            .occurredAt(submission.getOccurredAt().toString())
            .schemaVersion(PhoneSubmittedMessage.SCHEMA_VERSION)
            .build();
        try {
            String json = objectMapper.writeValueAsString(message);
            // Message key = reservationProcessId (anexo 15.5): mantiene el orden con los eventos del proceso.
            // Se espera la confirmacion del broker: si no llega, el estado local no cambia.
            reservationKafkaTemplate
                .send(phoneTopic, submission.getReservationProcessId(), json)
                .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("No se pudo serializar el telefono", error);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new ExternalServiceUnavailableException("Kafka", error);
        } catch (ExecutionException | TimeoutException error) {
            throw new ExternalServiceUnavailableException("Kafka", error);
        }
    }
}
