package ar.edu.um.turnos.reservas.reservation.infrastructure.web.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.um.turnos.reservas.IntegrationTest;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository.JpaReservationRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Autorizacion a nivel HTTP (enunciado 10.1): los tests de los casos de uso prueban la regla,
 * estos prueban que la regla llega a la API con la seguridad real de Spring.
 * Juan tiene una reserva confirmada; Ana, una esperando el telefono.
 */
@AutoConfigureMockMvc
@IntegrationTest
class ReservationAuthorizationIT {

    private static final String JUAN_PROCESS = "process-juan";
    private static final String ANA_PROCESS = "process-ana";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private JpaReservationRepository jpaReservationRepository;

    @BeforeEach
    void createReservations() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        LocalDate nextWeek = LocalDate.now().plusDays(7);

        Reservation juans = Reservation.fromHold(
            JUAN_PROCESS,
            "hold-juan",
            "juan",
            "patient-juan",
            15L,
            nextWeek,
            LocalTime.of(10, 0),
            now.plusSeconds(600),
            now
        );
        juans.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, now);
        juans.transitionTo(ReservationStatus.CONFIRMED, null, now);
        reservationRepository.save(juans);

        Reservation anas = Reservation.fromHold(
            ANA_PROCESS,
            "hold-ana",
            "ana",
            "patient-ana",
            15L,
            nextWeek,
            LocalTime.of(9, 30),
            now.plusSeconds(600),
            now
        );
        anas.transitionTo(ReservationStatus.WAITING_FOR_PHONE, null, now);
        reservationRepository.save(anas);
    }

    @AfterEach
    void cleanUp() {
        jpaReservationRepository.deleteAll();
    }

    private ReservationStatus statusOf(String processId) {
        return reservationRepository.findByReservationProcessId(processId).orElseThrow().getStatus();
    }

    @Test
    void everyEndpointRejectsRequestsWithoutToken() throws Exception {
        String date = LocalDate.now().plusDays(7).toString();
        List<MockHttpServletRequestBuilder> requests = List.of(
            get("/api/availability").param("professionalId", "15").param("from", date).param("to", date),
            get("/api/availability/agenda").param("professionalId", "15").param("from", date).param("to", date),
            get("/api/reservations"),
            post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content("{}"),
            get("/api/reservations/" + JUAN_PROCESS),
            post("/api/reservations/" + JUAN_PROCESS + "/phone")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phoneNumber\":\"+5492615551234\"}"),
            post("/api/reservations/" + JUAN_PROCESS + "/cancel")
        );

        for (MockHttpServletRequestBuilder request : requests) {
            mockMvc.perform(request).andExpect(status().isUnauthorized());
        }
        assertThat(statusOf(JUAN_PROCESS)).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void tokenNotSignedWithTheSharedSecretIsRejected() throws Exception {
        mockMvc
            .perform(get("/api/reservations").header(HttpHeaders.AUTHORIZATION, "Bearer eyJhbGciOiJIUzUxMiJ9.e30.firma-falsa"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser("ana")
    void cannotReadAnotherUsersReservation() throws Exception {
        mockMvc.perform(get("/api/reservations/" + JUAN_PROCESS)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser("ana")
    void cannotSubmitAPhoneForAnotherUsersReservation() throws Exception {
        mockMvc
            .perform(
                post("/api/reservations/" + JUAN_PROCESS + "/phone")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"phoneNumber\":\"+5492615551234\"}")
            )
            .andExpect(status().isForbidden());

        assertThat(statusOf(JUAN_PROCESS)).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    @WithMockUser("ana")
    void cannotCancelAnotherUsersReservation() throws Exception {
        mockMvc.perform(post("/api/reservations/" + JUAN_PROCESS + "/cancel")).andExpect(status().isForbidden());

        assertThat(statusOf(JUAN_PROCESS)).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    @WithMockUser("ana")
    void listOnlyContainsTheAuthenticatedUsersReservations() throws Exception {
        mockMvc
            .perform(get("/api/reservations"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].reservationProcessId").value(ANA_PROCESS));
    }

    @Test
    @WithMockUser("ana")
    void ownReservationDoesNotExposeIntegrationDetails() throws Exception {
        mockMvc
            .perform(get("/api/reservations/" + ANA_PROCESS))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("WAITING_FOR_PHONE"))
            .andExpect(jsonPath("$.startTime").value("09:30"))
            .andExpect(jsonPath("$.holdId").doesNotExist())
            .andExpect(jsonPath("$.externalPatientId").doesNotExist())
            .andExpect(jsonPath("$.requestEventId").doesNotExist())
            .andExpect(jsonPath("$.userLogin").doesNotExist());
    }

    @Test
    @WithMockUser("ana")
    void unknownReservationIsNotFound() throws Exception {
        mockMvc.perform(get("/api/reservations/process-que-no-existe")).andExpect(status().isNotFound());
    }
}
