package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.reservation.application.exception.CatedraRejectedException;
import ar.edu.um.turnos.reservas.reservation.domain.model.HoldGrant;
import ar.edu.um.turnos.reservas.reservation.domain.model.RemoteAppointment;
import ar.edu.um.turnos.reservas.reservation.domain.model.RemoteAppointmentStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Contrato REST con la catedra (anexo, secciones 9 a 13). MockRestServiceServer reemplaza la red:
 * verifica la URL, el metodo y el JSON exacto que mandan los adaptadores reales, y les responde
 * con los ejemplos del anexo.
 */
class CatedraRestContractTest {

    private static final String BASE_URL = "http://catedra.test";
    private static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;

    private MockRestServiceServer server;
    private RestClient restClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
    }

    @Test
    void holdRequestAndResponseFollowTheAnnex() {
        server
            .expect(requestTo(BASE_URL + "/api/appointment-holds"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(
                content()
                    .json(
                        """
                        { "professionalId": 15, "date": "2026-09-14", "startTime": "09:30", "externalPatientId": "user-42" }
                        """,
                        JsonCompareMode.STRICT
                    )
            )
            .andRespond(
                withStatus(HttpStatus.CREATED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(
                        """
                        { "holdId": "hold-6c0c2f41", "reservationProcessId": "process-a92b47d0", "status": "HELD", "expiresAt": "2026-09-10T14:44:50Z" }
                        """
                    )
            );

        HoldGrant grant = new CatedraAppointmentHoldAdapter(restClient).createHold(
            15L,
            LocalDate.of(2026, 9, 14),
            LocalTime.of(9, 30),
            "user-42"
        );

        assertThat(grant.getHoldId()).isEqualTo("hold-6c0c2f41");
        assertThat(grant.getReservationProcessId()).isEqualTo("process-a92b47d0");
        assertThat(grant.getExpiresAt()).isEqualTo(Instant.parse("2026-09-10T14:44:50Z"));
        server.verify();
    }

    @Test
    void confirmRequestFollowsTheAnnex() {
        server
            .expect(requestTo(BASE_URL + "/api/appointment-holds/hold-6c0c2f41/confirm"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(
                content()
                    .json(
                        """
                        { "externalPatientId": "user-42", "patientFirstName": "Juan", "patientLastName": "Perez" }
                        """,
                        JsonCompareMode.STRICT
                    )
            )
            .andRespond(
                withStatus(HttpStatus.ACCEPTED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(
                        """
                        { "reservationProcessId": "process-a92b47d0", "status": "WAITING_FOR_PHONE", "expiresAt": "2026-09-10T14:44:50Z" }
                        """
                    )
            );

        new CatedraAppointmentHoldAdapter(restClient).confirmHold("hold-6c0c2f41", "user-42", "Juan", "Perez");

        server.verify();
    }

    @Test
    void problemJsonIsTranslatedByItsCodeNotByItsText() {
        server
            .expect(requestTo(BASE_URL + "/api/appointment-holds"))
            .andRespond(
                withStatus(HttpStatus.CONFLICT)
                    .contentType(PROBLEM_JSON)
                    .body(
                        """
                        {
                          "type": "https://www.jhipster.tech/problem/problem-with-message",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "Slot already held",
                          "message": "error.http.409",
                          "path": "/api/appointment-holds",
                          "code": "SLOT_ALREADY_HELD"
                        }
                        """
                    )
            );

        assertThatThrownBy(() ->
            new CatedraAppointmentHoldAdapter(restClient).createHold(15L, LocalDate.of(2026, 9, 14), LocalTime.of(9, 30), "user-42")
        ).isInstanceOfSatisfying(CatedraRejectedException.class, rejected -> {
            assertThat(rejected.getHttpStatus()).isEqualTo(409);
            assertThat(rejected.getCode()).isEqualTo("SLOT_ALREADY_HELD");
        });
    }

    @Test
    void rejectionWithoutBodyKeepsTheHttpStatus() {
        // Los 401 y 403 de Spring Security pueden no traer code (anexo 13).
        server.expect(requestTo(BASE_URL + "/api/appointment-holds")).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() ->
            new CatedraAppointmentHoldAdapter(restClient).createHold(15L, LocalDate.of(2026, 9, 14), LocalTime.of(9, 30), "user-42")
        ).isInstanceOfSatisfying(CatedraRejectedException.class, rejected -> assertThat(rejected.getCode()).isEqualTo("HTTP_401"));
    }

    @Test
    void serverErrorMeansUnavailableNotRejected() {
        server.expect(requestTo(BASE_URL + "/api/appointment-holds")).andRespond(withServerError());

        assertThatThrownBy(() ->
            new CatedraAppointmentHoldAdapter(restClient).createHold(15L, LocalDate.of(2026, 9, 14), LocalTime.of(9, 30), "user-42")
        ).isInstanceOf(ExternalServiceUnavailableException.class);
    }

    @Test
    void appointmentListIsReadFromTheAnnexFormat() {
        server
            .expect(requestTo(BASE_URL + "/api/appointments?externalPatientId=user-42&page=0&size=100"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(
                withStatus(HttpStatus.OK)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(
                        """
                        [
                          {
                            "reservationId": 8251,
                            "reservationProcessId": "process-a92b47d0",
                            "externalPatientId": "user-42",
                            "appointmentDate": "2026-09-14",
                            "startTime": "09:30:00",
                            "endTime": "10:00:00",
                            "professionalId": 15,
                            "professionalFirstName": "Ana",
                            "professionalLastName": "Gomez",
                            "patientFirstName": "Juan",
                            "patientLastName": "Perez",
                            "patientPhone": "+5492615551234",
                            "status": "CONFIRMED",
                            "createdAt": "2026-09-10T14:35:00Z",
                            "confirmedAt": "2026-09-10T14:36:00Z",
                            "cancelledAt": null,
                            "cancellationReason": null
                          },
                          { "reservationProcessId": "process-futuro", "status": "ESTADO_NUEVO" }
                        ]
                        """
                    )
            );

        List<RemoteAppointment> appointments = new CatedraAppointmentLookupAdapter(restClient).findByExternalPatientId("user-42");

        // El estado que el anexo no define se descarta en vez de adivinarlo.
        assertThat(appointments).hasSize(1);
        assertThat(appointments.get(0).getReservationProcessId()).isEqualTo("process-a92b47d0");
        assertThat(appointments.get(0).getReservationId()).isEqualTo(8251L);
        assertThat(appointments.get(0).getStatus()).isEqualTo(RemoteAppointmentStatus.CONFIRMED);
        server.verify();
    }

    @Test
    void cancelRequestFollowsTheAnnex() {
        server
            .expect(requestTo(BASE_URL + "/api/appointments/process-a92b47d0/cancel"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(
                content()
                    .json(
                        """
                        { "reason": "Cancelada por el usuario" }
                        """,
                        JsonCompareMode.STRICT
                    )
            )
            .andRespond(
                withStatus(HttpStatus.OK)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(
                        """
                        { "reservationId": 8251, "reservationProcessId": "process-a92b47d0", "status": "CANCELLED", "cancelledAt": "2026-09-11T15:10:00Z" }
                        """
                    )
            );

        new CatedraAppointmentCancellationAdapter(restClient).cancel("process-a92b47d0", "Cancelada por el usuario");

        server.verify();
    }
}
