package ar.edu.um.turnos.reservas.availability.domain.ports.out;

import ar.edu.um.turnos.reservas.availability.domain.model.ScheduleBlock;
import java.util.List;
import java.util.Optional;

/** Agenda semanal de un profesional, consultada al servicio de catalogo. */
public interface ProfessionalSchedulePort {
    /** Optional vacio si el profesional no existe o esta deshabilitado. */
    Optional<List<ScheduleBlock>> findSchedule(Long professionalId);
}
