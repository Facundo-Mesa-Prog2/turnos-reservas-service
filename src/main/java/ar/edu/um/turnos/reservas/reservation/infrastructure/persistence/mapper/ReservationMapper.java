package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.mapper;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.entity.ReservationEntity;
import org.springframework.stereotype.Component;

@Component
public class ReservationMapper {

    public ReservationEntity toEntity(Reservation reservation) {
        if (reservation == null) {
            return null;
        }
        return ReservationEntity.builder()
            .reservationProcessId(reservation.getReservationProcessId())
            .holdId(reservation.getHoldId())
            .userLogin(reservation.getUserLogin())
            .externalPatientId(reservation.getExternalPatientId())
            .professionalId(reservation.getProfessionalId())
            .date(reservation.getDate())
            .startTime(reservation.getStartTime())
            .status(reservation.getStatus())
            .statusReason(reservation.getStatusReason())
            .requestEventId(reservation.getRequestEventId())
            .catedraReservationId(reservation.getCatedraReservationId())
            .expiresAt(reservation.getExpiresAt())
            .createdAt(reservation.getCreatedAt())
            .updatedAt(reservation.getUpdatedAt())
            .build();
    }

    public Reservation toDomainModel(ReservationEntity entity) {
        if (entity == null) {
            return null;
        }
        return Reservation.builder()
            .reservationProcessId(entity.getReservationProcessId())
            .holdId(entity.getHoldId())
            .userLogin(entity.getUserLogin())
            .externalPatientId(entity.getExternalPatientId())
            .professionalId(entity.getProfessionalId())
            .date(entity.getDate())
            .startTime(entity.getStartTime())
            .status(entity.getStatus())
            .statusReason(entity.getStatusReason())
            .requestEventId(entity.getRequestEventId())
            .catedraReservationId(entity.getCatedraReservationId())
            .expiresAt(entity.getExpiresAt())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .build();
    }
}
