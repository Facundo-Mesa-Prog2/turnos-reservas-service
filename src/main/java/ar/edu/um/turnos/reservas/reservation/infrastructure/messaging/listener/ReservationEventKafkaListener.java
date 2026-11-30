package ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.listener;

import ar.edu.um.turnos.reservas.reservation.domain.ports.in.ApplyReservationEventUseCase;
import ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.dto.ReservationEventMessage;
import ar.edu.um.turnos.reservas.reservation.infrastructure.messaging.mapper.ReservationEventMessageMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada: recibe los eventos del proceso de reserva desde Kafka. */
@Component
@RequiredArgsConstructor
public class ReservationEventKafkaListener {

    private static final Logger LOG = LoggerFactory.getLogger(ReservationEventKafkaListener.class);

    private final ApplyReservationEventUseCase applyReservationEventUseCase;
    private final ReservationEventMessageMapper mapper;
    private final ObjectMapper objectMapper;

    @KafkaListener(
        topics = "${catedra.kafka.actions-topic}",
        containerFactory = "reservationKafkaListenerContainerFactory",
        autoStartup = "${catedra.kafka.listener-auto-startup:true}"
    )
    public void onMessage(ConsumerRecord<String, String> record) {
        ReservationEventMessage message;
        try {
            message = objectMapper.readValue(record.value(), ReservationEventMessage.class);
        } catch (JsonProcessingException unreadable) {
            // Un mensaje ilegible no se va a arreglar reintentando: se registra y se descarta
            // para no bloquear los siguientes eventos de la particion.
            LOG.error("Mensaje ilegible en el topic de acciones (key={}), se descarta", record.key(), unreadable);
            return;
        }
        if (message.getEventId() == null || message.getReservationProcessId() == null) {
            LOG.error("Mensaje sin eventId o reservationProcessId (key={}), se descarta", record.key());
            return;
        }
        LOG.info("Evento {} ({}) para el proceso {}", message.getEventId(), message.getEventType(), message.getReservationProcessId());
        // Si esto lanza una excepcion (por ejemplo, la base caida), el error handler reintenta
        // y el offset no avanza hasta que se proceso: se confirma despues de persistir.
        applyReservationEventUseCase.applyEvent(mapper.toDomain(message));
    }
}
