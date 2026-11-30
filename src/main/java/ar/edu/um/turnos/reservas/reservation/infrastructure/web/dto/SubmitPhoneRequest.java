package ar.edu.um.turnos.reservas.reservation.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SubmitPhoneRequest {

    @NotBlank
    @Size(max = 30)
    private String phoneNumber;
}
