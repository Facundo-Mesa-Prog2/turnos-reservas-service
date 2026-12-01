package ar.edu.um.turnos.reservas.reservation.domain.model.page;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Pagina pedida, sin depender de Spring (igual que en el catalogo). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageRequest {

    private int page;
    private int size;
}
