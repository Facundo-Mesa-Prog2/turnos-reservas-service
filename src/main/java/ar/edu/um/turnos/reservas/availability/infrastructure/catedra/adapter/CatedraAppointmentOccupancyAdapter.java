package ar.edu.um.turnos.reservas.availability.infrastructure.catedra.adapter;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.availability.domain.model.Occupancy;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.AppointmentOccupancyPort;
import ar.edu.um.turnos.reservas.availability.infrastructure.catedra.dto.OccupanciesResponse;
import ar.edu.um.turnos.reservas.availability.infrastructure.catedra.mapper.CatedraOccupancyMapper;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@RequiredArgsConstructor
public class CatedraAppointmentOccupancyAdapter implements AppointmentOccupancyPort {

    private final RestClient catedraRestClient;
    private final CatedraOccupancyMapper mapper;

    @Override
    public List<Occupancy> findOccupancies(Long professionalId, LocalDate from, LocalDate to) {
        try {
            OccupanciesResponse response = catedraRestClient
                .get()
                .uri(uri ->
                    uri
                        .path("/api/appointment-occupancies")
                        .queryParam("professionalId", professionalId)
                        .queryParam("from", from)
                        .queryParam("to", to)
                        .build()
                )
                .retrieve()
                .body(OccupanciesResponse.class);
            if (response == null || response.getOccupancies() == null) {
                return List.of();
            }
            return response.getOccupancies().stream().map(mapper::toDomain).toList();
        } catch (RestClientException error) {
            throw new ExternalServiceUnavailableException("la catedra", error);
        }
    }
}
