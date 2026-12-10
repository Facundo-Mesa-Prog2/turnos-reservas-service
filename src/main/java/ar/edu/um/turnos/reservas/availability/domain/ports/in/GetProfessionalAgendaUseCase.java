package ar.edu.um.turnos.reservas.availability.domain.ports.in;

import ar.edu.um.turnos.reservas.availability.domain.model.AgendaSlot;
import java.time.LocalDate;
import java.util.List;

/**
 * Agenda completa de un profesional: todos los turnos futuros del rango, libres y ocupados.
 * Sirve para que el usuario vea que el profesional atiende aunque hoy no tenga lugar.
 */
public interface GetProfessionalAgendaUseCase {
    List<AgendaSlot> getAgenda(Long professionalId, LocalDate from, LocalDate to);
}
