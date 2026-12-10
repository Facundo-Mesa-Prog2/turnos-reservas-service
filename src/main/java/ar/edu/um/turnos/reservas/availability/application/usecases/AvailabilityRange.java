package ar.edu.um.turnos.reservas.availability.application.usecases;

import ar.edu.um.turnos.reservas.availability.application.exception.InvalidAvailabilityRangeException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Reglas del rango de fechas, compartidas por la disponibilidad y la agenda. */
final class AvailabilityRange {

    static final int MAX_RANGE_DAYS = 30;

    private AvailabilityRange() {}

    static void validate(LocalDate from, LocalDate to, LocalDate today) {
        if (from.isBefore(today)) {
            throw new InvalidAvailabilityRangeException("El rango no puede empezar antes de hoy.");
        }
        if (to.isBefore(from)) {
            throw new InvalidAvailabilityRangeException("La fecha final no puede ser anterior a la inicial.");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_RANGE_DAYS) {
            throw new InvalidAvailabilityRangeException("El rango no puede superar " + MAX_RANGE_DAYS + " dias.");
        }
    }
}
