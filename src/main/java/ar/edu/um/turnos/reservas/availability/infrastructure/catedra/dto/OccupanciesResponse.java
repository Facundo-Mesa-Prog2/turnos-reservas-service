package ar.edu.um.turnos.reservas.availability.infrastructure.catedra.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Respuesta de GET /api/appointment-occupancies (anexo, seccion 8). */
@Getter
@Setter
@NoArgsConstructor
public class OccupanciesResponse {

    private Long professionalId;
    private LocalDate from;
    private LocalDate to;
    private List<OccupancyDto> occupancies;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class OccupancyDto {

        private LocalDate date;
        private LocalTime startTime;
        private String status;
        private Instant expiresAt;
    }
}
