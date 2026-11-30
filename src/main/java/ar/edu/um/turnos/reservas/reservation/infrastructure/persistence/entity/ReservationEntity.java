package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.entity;

import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * La clave es el reservationProcessId que asigna la catedra (como los ids del catalogo):
 * guardar dos veces el mismo proceso actualiza la fila, no crea otra.
 */
@Getter
@Setter
@Entity
@Table(name = "reservation")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationEntity {

    @Id
    @Column(name = "reservation_process_id", length = 100)
    private String reservationProcessId;

    @Column(name = "hold_id", nullable = false, length = 100)
    private String holdId;

    @Column(name = "user_login", nullable = false, length = 50)
    private String userLogin;

    @Column(name = "external_patient_id", nullable = false, length = 100)
    private String externalPatientId;

    @Column(name = "professional_id", nullable = false)
    private Long professionalId;

    @Column(name = "appointment_date", nullable = false)
    private LocalDate date;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ReservationStatus status;

    @Column(name = "status_reason", length = 100)
    private String statusReason;

    @Column(name = "request_event_id", length = 100)
    private String requestEventId;

    @Column(name = "catedra_reservation_id")
    private Long catedraReservationId;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
