package ar.edu.um.turnos.reservas.reservation.infrastructure.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Las mismas restricciones que exige la catedra al confirmar el hold (anexo, seccion 10). */
@Getter
@Setter
@NoArgsConstructor
public class StartReservationRequest {

    @NotNull
    private Long professionalId;

    @NotNull
    private LocalDate date;

    @NotNull
    @JsonFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotBlank
    @Size(min = 2, max = 100)
    private String patientFirstName;

    @NotBlank
    @Size(min = 2, max = 100)
    private String patientLastName;
}
