package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.adapter;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.reservation.application.exception.CatedraRejectedException;
import ar.edu.um.turnos.reservas.reservation.domain.model.HoldGrant;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.AppointmentHoldPort;
import ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto.CatedraProblem;
import ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto.ConfirmHoldRequest;
import ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto.HoldRequest;
import ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto.HoldResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@RequiredArgsConstructor
public class CatedraAppointmentHoldAdapter implements AppointmentHoldPort {

    private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    private final RestClient catedraRestClient;

    @Override
    public HoldGrant createHold(Long professionalId, LocalDate date, LocalTime startTime, String externalPatientId) {
        HoldRequest request = HoldRequest.builder()
            .professionalId(professionalId)
            .date(date)
            .startTime(startTime.format(HOUR_MINUTE))
            .externalPatientId(externalPatientId)
            .build();
        try {
            HoldResponse response = catedraRestClient
                .post()
                .uri("/api/appointment-holds")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(HoldResponse.class);
            if (response == null || response.getReservationProcessId() == null) {
                throw new ExternalServiceUnavailableException("la catedra", new IllegalStateException("hold sin cuerpo"));
            }
            return HoldGrant.builder()
                .holdId(response.getHoldId())
                .reservationProcessId(response.getReservationProcessId())
                .expiresAt(response.getExpiresAt())
                .build();
        } catch (HttpClientErrorException rejected) {
            throw toRejection(rejected);
        } catch (RestClientException error) {
            throw new ExternalServiceUnavailableException("la catedra", error);
        }
    }

    @Override
    public void confirmHold(String holdId, String externalPatientId, String patientFirstName, String patientLastName) {
        ConfirmHoldRequest request = ConfirmHoldRequest.builder()
            .externalPatientId(externalPatientId)
            .patientFirstName(patientFirstName)
            .patientLastName(patientLastName)
            .build();
        try {
            catedraRestClient
                .post()
                .uri("/api/appointment-holds/{holdId}/confirm", holdId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toBodilessEntity();
        } catch (HttpClientErrorException rejected) {
            throw toRejection(rejected);
        } catch (RestClientException error) {
            throw new ExternalServiceUnavailableException("la catedra", error);
        }
    }

    /** Solo los 4xx son rechazos funcionales; los 5xx y los timeouts son indisponibilidad. */
    private CatedraRejectedException toRejection(HttpClientErrorException error) {
        CatedraProblem problem = null;
        try {
            problem = error.getResponseBodyAs(CatedraProblem.class);
        } catch (RuntimeException unreadable) {
            // Cuerpo vacio o no JSON (por ejemplo, un 401/403 de Spring Security): se usa solo el status.
        }
        String code = problem != null && problem.getCode() != null ? problem.getCode() : "HTTP_" + error.getStatusCode().value();
        String detail = problem != null ? problem.getDetail() : null;
        return new CatedraRejectedException(error.getStatusCode().value(), code, detail);
    }
}
