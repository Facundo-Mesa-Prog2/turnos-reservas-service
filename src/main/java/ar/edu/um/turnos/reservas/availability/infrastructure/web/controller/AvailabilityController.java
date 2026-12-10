package ar.edu.um.turnos.reservas.availability.infrastructure.web.controller;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.availability.application.exception.InvalidAvailabilityRangeException;
import ar.edu.um.turnos.reservas.availability.application.exception.ProfessionalNotFoundException;
import ar.edu.um.turnos.reservas.availability.domain.ports.in.GetAvailabilityUseCase;
import ar.edu.um.turnos.reservas.availability.domain.ports.in.GetProfessionalAgendaUseCase;
import ar.edu.um.turnos.reservas.availability.infrastructure.web.dto.AgendaSlotResponse;
import ar.edu.um.turnos.reservas.availability.infrastructure.web.dto.AvailableSlotResponse;
import ar.edu.um.turnos.reservas.availability.infrastructure.web.mapper.AvailableSlotDtoMapper;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/availability")
@RequiredArgsConstructor
public class AvailabilityController {

    private static final Logger LOG = LoggerFactory.getLogger(AvailabilityController.class);

    private final GetAvailabilityUseCase getAvailabilityUseCase;
    private final GetProfessionalAgendaUseCase getProfessionalAgendaUseCase;
    private final AvailableSlotDtoMapper mapper;

    @GetMapping
    public ResponseEntity<List<AvailableSlotResponse>> getAvailability(
        @RequestParam Long professionalId,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        List<AvailableSlotResponse> slots = getAvailabilityUseCase
            .getAvailability(professionalId, from, to)
            .stream()
            .map(mapper::toResponse)
            .toList();
        return ResponseEntity.ok(slots);
    }

    /**
     * Agenda completa: todos los turnos futuros con su estado (AVAILABLE, HELD o RESERVED). Con un
     * profesional muy pedido, la app puede mostrar que atiende aunque hoy este todo ocupado.
     */
    @GetMapping("/agenda")
    public ResponseEntity<List<AgendaSlotResponse>> getAgenda(
        @RequestParam Long professionalId,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        List<AgendaSlotResponse> slots = getProfessionalAgendaUseCase
            .getAgenda(professionalId, from, to)
            .stream()
            .map(mapper::toResponse)
            .toList();
        return ResponseEntity.ok(slots);
    }

    @ExceptionHandler(InvalidAvailabilityRangeException.class)
    ProblemDetail handleInvalidRange(InvalidAvailabilityRangeException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler(ProfessionalNotFoundException.class)
    ProblemDetail handleProfessionalNotFound(ProfessionalNotFoundException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
    }

    /** Decision del CU-7: si no se puede verificar, se informa el error en vez de mostrar slots sin verificar. */
    @ExceptionHandler(ExternalServiceUnavailableException.class)
    ProblemDetail handleExternalServiceUnavailable(ExternalServiceUnavailableException error) {
        LOG.warn("Disponibilidad no verificable: {}", error.getMessage(), error.getCause());
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.SERVICE_UNAVAILABLE,
            "No se puede verificar la disponibilidad en este momento. Intente nuevamente en unos minutos."
        );
    }
}
