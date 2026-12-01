package ar.edu.um.turnos.reservas.reservation.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Lo que la catedra tiene persistido sobre un proceso. Es la fuente de verdad cuando el estado
 * local quedo atrasado (evento perdido, timeout o reinicio).
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemoteAppointment {

    private String reservationProcessId;
    private Long reservationId;
    private RemoteAppointmentStatus status;
}
