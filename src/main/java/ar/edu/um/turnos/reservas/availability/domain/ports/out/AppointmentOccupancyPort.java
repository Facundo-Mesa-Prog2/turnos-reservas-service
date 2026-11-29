package ar.edu.um.turnos.reservas.availability.domain.ports.out;

import ar.edu.um.turnos.reservas.availability.domain.model.Occupancy;
import java.time.LocalDate;
import java.util.List;

/** Slots ocupados de un profesional, consultados a la catedra en cada pedido (no se cachean). */
public interface AppointmentOccupancyPort {
    List<Occupancy> findOccupancies(Long professionalId, LocalDate from, LocalDate to);
}
