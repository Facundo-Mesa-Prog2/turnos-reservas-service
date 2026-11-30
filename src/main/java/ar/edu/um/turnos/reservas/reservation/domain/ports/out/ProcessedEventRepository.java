package ar.edu.um.turnos.reservas.reservation.domain.ports.out;

import java.time.Instant;

/** Registro de eventos ya procesados: la idempotencia se decide por eventId (anexo 15.1 y 18.1). */
public interface ProcessedEventRepository {
    boolean isProcessed(String eventId);

    void markProcessed(String eventId, String eventType, Instant processedAt);
}
