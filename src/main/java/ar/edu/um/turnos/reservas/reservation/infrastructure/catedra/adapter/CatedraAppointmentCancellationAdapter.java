package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.adapter;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.AppointmentCancellationPort;
import ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto.CancelRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@RequiredArgsConstructor
public class CatedraAppointmentCancellationAdapter implements AppointmentCancellationPort {

    private final RestClient catedraRestClient;

    @Override
    public void cancel(String reservationProcessId, String reason) {
        try {
            catedraRestClient
                .post()
                .uri("/api/appointments/{reservationProcessId}/cancel", reservationProcessId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CancelRequest(reason))
                .retrieve()
                .toBodilessEntity();
        } catch (HttpClientErrorException rejected) {
            throw CatedraErrors.toRejection(rejected);
        } catch (RestClientException error) {
            throw new ExternalServiceUnavailableException("la catedra", error);
        }
    }
}
