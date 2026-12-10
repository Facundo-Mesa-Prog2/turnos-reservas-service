package ar.edu.um.turnos.reservas.availability.domain.model;

/** Estado de un turno de la agenda, visto por el usuario. */
public enum SlotStatus {
    /** Libre: se puede reservar. */
    AVAILABLE,
    /** Alguien lo tiene bloqueado (hold) y esta completando la reserva: puede liberarse en unos minutos. */
    HELD,
    /** Reservado: confirmado en la catedra. */
    RESERVED;

    /**
     * La catedra informa CONFIRMED o HELD (anexo, seccion 8). Cualquier otro valor se toma como
     * reservado: ante la duda, un turno no se ofrece como libre.
     */
    public static SlotStatus fromOccupancy(String catedraStatus) {
        return "HELD".equals(catedraStatus) ? HELD : RESERVED;
    }
}
