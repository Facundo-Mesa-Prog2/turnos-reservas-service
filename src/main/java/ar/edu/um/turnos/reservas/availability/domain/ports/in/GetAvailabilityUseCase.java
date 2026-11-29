package ar.edu.um.turnos.reservas.availability.domain.ports.in;

import ar.edu.um.turnos.reservas.availability.domain.model.AvailableSlot;
import java.time.LocalDate;
import java.util.List;

public interface GetAvailabilityUseCase {
    List<AvailableSlot> getAvailability(Long professionalId, LocalDate from, LocalDate to);
}
