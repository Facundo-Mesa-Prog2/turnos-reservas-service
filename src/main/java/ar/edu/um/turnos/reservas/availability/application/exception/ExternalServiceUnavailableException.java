package ar.edu.um.turnos.reservas.availability.application.exception;

/** Un sistema externo (catalogo o catedra) no respondio o respondio con error. */
public class ExternalServiceUnavailableException extends RuntimeException {

    public ExternalServiceUnavailableException(String service, Throwable cause) {
        super("No se pudo consultar " + service, cause);
    }
}
