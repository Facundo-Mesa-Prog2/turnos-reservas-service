package ar.edu.um.turnos.reservas.reservation.domain.model;

import java.time.LocalDate;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Datos para iniciar una reserva. El login sale del JWT, nunca del cuerpo del pedido. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StartReservationCommand {

    private String userLogin;
    private Long professionalId;
    private LocalDate date;
    private LocalTime startTime;
    private String patientFirstName;
    private String patientLastName;
}
