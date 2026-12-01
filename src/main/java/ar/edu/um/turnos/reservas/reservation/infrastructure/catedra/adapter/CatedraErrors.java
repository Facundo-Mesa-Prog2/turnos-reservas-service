package ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.adapter;

import ar.edu.um.turnos.reservas.reservation.application.exception.CatedraRejectedException;
import ar.edu.um.turnos.reservas.reservation.infrastructure.catedra.dto.CatedraProblem;
import org.springframework.web.client.HttpClientErrorException;

/** Traduce un 4xx de la catedra a un rechazo funcional, leyendo el code del problem+json. */
final class CatedraErrors {

    private CatedraErrors() {}

    static CatedraRejectedException toRejection(HttpClientErrorException error) {
        CatedraProblem problem = null;
        try {
            problem = error.getResponseBodyAs(CatedraProblem.class);
        } catch (RuntimeException unreadable) {
            // Cuerpo vacio o no JSON (por ejemplo, un 401/403 de Spring Security): se usa solo el status.
        }
        String code = problem != null && problem.getCode() != null ? problem.getCode() : "HTTP_" + error.getStatusCode().value();
        String detail = problem != null ? problem.getDetail() : null;
        return new CatedraRejectedException(error.getStatusCode().value(), code, detail);
    }
}
