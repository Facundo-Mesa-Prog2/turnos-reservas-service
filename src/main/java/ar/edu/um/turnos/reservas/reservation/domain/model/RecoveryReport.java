package ar.edu.um.turnos.reservas.reservation.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Resultado de una pasada de recuperacion, para que quede en los logs (reintentos observables). */
@Getter
@AllArgsConstructor
public class RecoveryReport {

    /** Procesos locales sin terminar que se revisaron. */
    private int checked;

    /** Procesos que cambiaron de estado. */
    private int updated;

    /** Procesos que no se pudieron verificar en esta pasada (catedra caida, error); se reintentan en la proxima. */
    private int unresolved;
}
