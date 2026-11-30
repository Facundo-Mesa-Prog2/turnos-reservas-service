package ar.edu.um.turnos.reservas.reservation.infrastructure.web.mapper;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.StartReservationCommand;
import ar.edu.um.turnos.reservas.reservation.infrastructure.web.dto.ReservationResponse;
import ar.edu.um.turnos.reservas.reservation.infrastructure.web.dto.StartReservationRequest;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class ReservationDtoMapper {

    private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    public StartReservationCommand toCommand(StartReservationRequest request, String userLogin) {
        return StartReservationCommand.builder()
            .userLogin(userLogin)
            .professionalId(request.getProfessionalId())
            .date(request.getDate())
            .startTime(request.getStartTime())
            .patientFirstName(request.getPatientFirstName().trim())
            .patientLastName(request.getPatientLastName().trim())
            .build();
    }

    public ReservationResponse toResponse(Reservation reservation) {
        return ReservationResponse.builder()
            .reservationProcessId(reservation.getReservationProcessId())
            .status(reservation.getStatus().name())
            .statusReason(reservation.getStatusReason())
            .professionalId(reservation.getProfessionalId())
            .date(reservation.getDate())
            .startTime(reservation.getStartTime().format(HOUR_MINUTE))
            .expiresAt(reservation.getExpiresAt())
            .build();
    }
}
