package ar.edu.um.turnos.reservas.reservation.infrastructure.config;

import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@EnableKafka
@Configuration
public class ReservationKafkaConfig {

    @Bean
    public ConsumerFactory<String, String> reservationConsumerFactory(
        @Value("${catedra.kafka.bootstrap-servers}") String bootstrapServers,
        @Value("${catedra.kafka.group-id}") String groupId
    ) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        // earliest y no latest (a diferencia del catalogo): estos eventos traen estado que no se puede
        // recalcular. Si el servicio arranca por primera vez con eventos pendientes, no se pierden.
        // Reprocesar historia es seguro porque la idempotencia esta en processed_event.
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> reservationKafkaListenerContainerFactory(
        ConsumerFactory<String, String> reservationConsumerFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(reservationConsumerFactory);
        // Reintentos limitados y observables (anexo 18.4): 5 intentos cada 2 segundos, despues se registra el error.
        factory.setCommonErrorHandler(new DefaultErrorHandler(new FixedBackOff(2000L, 5L)));
        return factory;
    }
}
