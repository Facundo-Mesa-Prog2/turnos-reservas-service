package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.adapter;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.reservation.domain.model.RemoteAppointment;
import ar.edu.um.turnos.reservas.reservation.domain.model.RemoteAppointmentStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.AppointmentLookupPort;
import ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto.AppointmentSummary;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@RequiredArgsConstructor
public class CatedraAppointmentLookupAdapter implements AppointmentLookupPort {

    private static final Logger LOG = LoggerFactory.getLogger(CatedraAppointmentLookupAdapter.class);

    static final int PAGE_SIZE = 100;

    /** Tope de paginas por paciente: evita un bucle sin fin si la API devolviera siempre paginas llenas. */
    static final int MAX_PAGES = 10;

    private final RestClient catedraRestClient;

    @Override
    public List<RemoteAppointment> findByExternalPatientId(String externalPatientId) {
        List<RemoteAppointment> result = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            AppointmentSummary[] body = fetchPage(externalPatientId, page);
            if (body == null || body.length == 0) {
                break;
            }
            for (AppointmentSummary summary : body) {
                toDomain(summary).ifPresent(result::add);
            }
            if (body.length < PAGE_SIZE) {
                break;
            }
        }
        return result;
    }

    private AppointmentSummary[] fetchPage(String externalPatientId, int page) {
        try {
            return catedraRestClient
                .get()
                .uri(builder ->
                    builder
                        .path("/api/appointments")
                        .queryParam("externalPatientId", externalPatientId)
                        .queryParam("page", page)
                        .queryParam("size", PAGE_SIZE)
                        .build()
                )
                .retrieve()
                .body(AppointmentSummary[].class);
        } catch (HttpClientErrorException rejected) {
            throw CatedraErrors.toRejection(rejected);
        } catch (RestClientException error) {
            throw new ExternalServiceUnavailableException("la catedra", error);
        }
    }

    private Optional<RemoteAppointment> toDomain(AppointmentSummary summary) {
        try {
            return Optional.of(
                RemoteAppointment.builder()
                    .reservationProcessId(summary.getReservationProcessId())
                    .reservationId(summary.getReservationId())
                    .status(RemoteAppointmentStatus.valueOf(summary.getStatus()))
                    .build()
            );
        } catch (IllegalArgumentException | NullPointerException unknown) {
            // Un estado que el anexo no define no se adivina: se ignora ese registro y se deja el proceso como esta.
            LOG.warn("Estado desconocido '{}' para el proceso {}, se ignora", summary.getStatus(), summary.getReservationProcessId());
            return Optional.empty();
        }
    }
}
