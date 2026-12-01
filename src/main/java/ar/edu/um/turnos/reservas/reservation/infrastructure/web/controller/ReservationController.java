package ar.edu.um.turnos.reservas.reservation.infrastructure.web.controller;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.availability.application.exception.InvalidAvailabilityRangeException;
import ar.edu.um.turnos.reservas.availability.application.exception.ProfessionalNotFoundException;
import ar.edu.um.turnos.reservas.reservation.application.exception.CancellationTooLateException;
import ar.edu.um.turnos.reservas.reservation.application.exception.InvalidPhoneNumberException;
import ar.edu.um.turnos.reservas.reservation.application.exception.PhoneNotExpectedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationAccessDeniedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationNotCancellableException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationNotFoundException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationRejectedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.SlotNotAvailableException;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageRequest;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.CancelReservationUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.GetReservationUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.ListMyReservationsUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.StartReservationUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.SubmitPhoneUseCase;
import ar.edu.um.turnos.reservas.reservation.infrastructure.web.dto.PageResponse;
import ar.edu.um.turnos.reservas.reservation.infrastructure.web.dto.ReservationResponse;
import ar.edu.um.turnos.reservas.reservation.infrastructure.web.dto.StartReservationRequest;
import ar.edu.um.turnos.reservas.reservation.infrastructure.web.dto.SubmitPhoneRequest;
import ar.edu.um.turnos.reservas.reservation.infrastructure.web.mapper.ReservationDtoMapper;
import ar.edu.um.turnos.reservas.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private static final Logger LOG = LoggerFactory.getLogger(ReservationController.class);

    private static final int MAX_PAGE_SIZE = 100;

    private final StartReservationUseCase startReservationUseCase;
    private final GetReservationUseCase getReservationUseCase;
    private final SubmitPhoneUseCase submitPhoneUseCase;
    private final ListMyReservationsUseCase listMyReservationsUseCase;
    private final CancelReservationUseCase cancelReservationUseCase;
    private final ReservationDtoMapper mapper;

    /** CU-8: 202 porque el resultado final llega despues por Kafka; la app consulta el estado (CU-9). */
    @PostMapping
    public ResponseEntity<ReservationResponse> startReservation(@Valid @RequestBody StartReservationRequest request) {
        Reservation reservation = startReservationUseCase.startReservation(mapper.toCommand(request, currentUserLogin()));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(mapper.toResponse(reservation));
    }

    /** CU-9: estado actual del proceso, solo para su duenio. */
    @GetMapping("/{reservationProcessId}")
    public ResponseEntity<ReservationResponse> getReservation(@PathVariable String reservationProcessId) {
        return ResponseEntity.ok(mapper.toResponse(getReservationUseCase.getReservation(reservationProcessId, currentUserLogin())));
    }

    /** CU-8, paso 5: 202 porque el resultado (confirmada o rechazada) llega despues por Kafka. */
    @PostMapping("/{reservationProcessId}/phone")
    public ResponseEntity<ReservationResponse> submitPhone(
        @PathVariable String reservationProcessId,
        @Valid @RequestBody SubmitPhoneRequest request
    ) {
        Reservation reservation = submitPhoneUseCase.submitPhone(reservationProcessId, currentUserLogin(), request.getPhoneNumber());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(mapper.toResponse(reservation));
    }

    /** CU-10: solo las reservas del usuario del token, la mas proxima primero. */
    @GetMapping
    public ResponseEntity<PageResponse<ReservationResponse>> listMyReservations(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageRequest = PageRequest.builder().page(Math.max(page, 0)).size(Math.min(Math.max(size, 1), MAX_PAGE_SIZE)).build();
        return ResponseEntity.ok(mapper.toPageResponse(listMyReservationsUseCase.listMyReservations(currentUserLogin(), pageRequest)));
    }

    /** CU-11: sincronico, la catedra responde en el momento. */
    @PostMapping("/{reservationProcessId}/cancel")
    public ResponseEntity<ReservationResponse> cancelReservation(@PathVariable String reservationProcessId) {
        return ResponseEntity.ok(mapper.toResponse(cancelReservationUseCase.cancelReservation(reservationProcessId, currentUserLogin())));
    }

    private String currentUserLogin() {
        return SecurityUtils.getCurrentUserLogin().orElseThrow(() -> new AccessDeniedException("Usuario no autenticado"));
    }

    @ExceptionHandler(SlotNotAvailableException.class)
    ProblemDetail handleSlotNotAvailable(SlotNotAvailableException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, error.getMessage());
    }

    @ExceptionHandler(InvalidPhoneNumberException.class)
    ProblemDetail handleInvalidPhone(InvalidPhoneNumberException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler({ ReservationNotCancellableException.class, CancellationTooLateException.class })
    ProblemDetail handleNotCancellable(RuntimeException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, error.getMessage());
    }

    @ExceptionHandler(PhoneNotExpectedException.class)
    ProblemDetail handlePhoneNotExpected(PhoneNotExpectedException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, error.getMessage());
    }

    @ExceptionHandler({ ReservationNotFoundException.class, ProfessionalNotFoundException.class })
    ProblemDetail handleNotFound(RuntimeException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
    }

    @ExceptionHandler(ReservationAccessDeniedException.class)
    ProblemDetail handleAccessDenied(ReservationAccessDeniedException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, error.getMessage());
    }

    @ExceptionHandler(InvalidAvailabilityRangeException.class)
    ProblemDetail handleInvalidDate(InvalidAvailabilityRangeException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler(ReservationRejectedException.class)
    ProblemDetail handleRejected(ReservationRejectedException error) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
        problem.setProperty("code", error.getCode());
        return problem;
    }

    @ExceptionHandler(ExternalServiceUnavailableException.class)
    ProblemDetail handleUnavailable(ExternalServiceUnavailableException error) {
        LOG.warn("Operacion de reserva no completada: {}", error.getMessage(), error.getCause());
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.SERVICE_UNAVAILABLE,
            "No se pudo completar la operacion en este momento. Intente nuevamente en unos minutos."
        );
    }
}
