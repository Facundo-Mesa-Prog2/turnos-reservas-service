package ar.edu.um.turnos.reservas.availability.domain.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Un slot no disponible segun la catedra: reserva confirmada (CONFIRMED) o hold activo (HELD). */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Occupancy {

    private LocalDate date;
    private LocalTime startTime;
    private String status;

    public LocalDateTime startDateTime() {
        return LocalDateTime.of(date, startTime);
    }
}
