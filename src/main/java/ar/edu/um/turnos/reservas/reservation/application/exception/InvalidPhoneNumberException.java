package ar.edu.um.turnos.reservas.reservation.application.exception;

public class InvalidPhoneNumberException extends RuntimeException {

    public InvalidPhoneNumberException() {
        super("El telefono no es valido: debe tener entre 7 y 15 digitos, opcionalmente con + adelante.");
    }
}
