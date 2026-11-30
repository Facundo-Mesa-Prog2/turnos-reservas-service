package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.adapter;

import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ProcessedEventRepository;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.entity.ProcessedEventEntity;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository.JpaProcessedEventRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaProcessedEventRepositoryAdapter implements ProcessedEventRepository {

    private final JpaProcessedEventRepository jpaRepository;

    @Override
    public boolean isProcessed(String eventId) {
        return jpaRepository.existsById(eventId);
    }

    @Override
    public void markProcessed(String eventId, String eventType, Instant processedAt) {
        jpaRepository.save(ProcessedEventEntity.builder().eventId(eventId).eventType(eventType).processedAt(processedAt).build());
    }
}
