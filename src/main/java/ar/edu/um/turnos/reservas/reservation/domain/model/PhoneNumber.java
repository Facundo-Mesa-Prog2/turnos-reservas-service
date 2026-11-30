package ar.edu.um.turnos.reservas.reservation.domain.model;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Regla del anexo (15.5): antes de validar se eliminan espacios, guiones, parentesis y puntos;
 * el resultado debe cumplir ^\+?[0-9]{7,15}$. Se valida aca tambien para que el usuario
 * se entere en el momento, sin esperar el rechazo de la catedra por Kafka.
 */
public final class PhoneNumber {

    private static final Pattern SEPARATORS = Pattern.compile("[\\s\\-().]");
    private static final Pattern VALID = Pattern.compile("^\\+?[0-9]{7,15}$");

    private PhoneNumber() {}

    public static Optional<String> normalize(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String normalized = SEPARATORS.matcher(raw).replaceAll("");
        return VALID.matcher(normalized).matches() ? Optional.of(normalized) : Optional.empty();
    }
}
