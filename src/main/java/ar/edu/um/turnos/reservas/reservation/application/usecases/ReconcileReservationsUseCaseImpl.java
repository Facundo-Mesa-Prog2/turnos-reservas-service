package ar.edu.um.turnos.reservas.reservation.application.usecases;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.reservation.application.exception.CatedraRejectedException;
import ar.edu.um.turnos.reservas.reservation.application.service.ReservationStateService;
import ar.edu.um.turnos.reservas.reservation.domain.model.RecoveryAction;
import ar.edu.um.turnos.reservas.reservation.domain.model.RecoveryReport;
import ar.edu.um.turnos.reservas.reservation.domain.model.RemoteAppointment;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.ReconcileReservationsUseCase;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.AppointmentLookupPort;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Recuperacion de procesos interrumpidos (enunciado 8, anexo 18.3 y 18.4). Un timeout no prueba
 * que algo haya fallado: antes de cambiar el estado local se consulta a la catedra por los
 * identificadores persistidos.
 */
@Component
public class ReconcileReservationsUseCaseImpl implements ReconcileReservationsUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(ReconcileReservationsUseCaseImpl.class);

    private final ReservationRepository reservationRepository;
    private final AppointmentLookupPort appointmentLookupPort;
    private final ReservationStateService reservationStateService;
    private final Clock clock;
    private final Duration expirationGrace;

    public ReconcileReservationsUseCaseImpl(
        ReservationRepository reservationRepository,
        AppointmentLookupPort appointmentLookupPort,
        ReservationStateService reservationStateService,
        Clock clock,
        @Value("${reservas.recovery.expiration-grace:PT1M}") Duration expirationGrace
    ) {
        this.reservationRepository = reservationRepository;
        this.appointmentLookupPort = appointmentLookupPort;
        this.reservationStateService = reservationStateService;
        this.clock = clock;
        this.expirationGrace = expirationGrace;
    }

    @Override
    public RecoveryReport reconcilePending() {
        List<Reservation> pending = reservationRepository.findUnfinished();
        // Una consulta por paciente y no por proceso: un usuario tiene un solo externalPatientId.
        Map<String, List<Reservation>> byPatient = pending
            .stream()
            .collect(Collectors.groupingBy(Reservation::getExternalPatientId, LinkedHashMap::new, Collectors.toList()));

        int updated = 0;
        int unresolved = 0;
        for (Map.Entry<String, List<Reservation>> entry : byPatient.entrySet()) {
            Map<String, RemoteAppointment> remote;
            try {
                remote = appointmentLookupPort
                    .findByExternalPatientId(entry.getKey())
                    .stream()
                    .collect(Collectors.toMap(RemoteAppointment::getReservationProcessId, Function.identity(), (first, second) -> first));
            } catch (ExternalServiceUnavailableException | CatedraRejectedException error) {
                // Sin la catedra no se decide nada: se reintenta en la proxima pasada, no en un bucle.
                LOG.warn("No se pudo consultar la catedra para recuperar {} procesos: {}", entry.getValue().size(), error.getMessage());
                unresolved += entry.getValue().size();
                continue;
            }
            for (Reservation reservation : entry.getValue()) {
                try {
                    if (reconcile(reservation, Optional.ofNullable(remote.get(reservation.getReservationProcessId())))) {
                        updated++;
                    }
                } catch (RuntimeException error) {
                    // Un proceso que falla no frena a los demas.
                    LOG.error("Error al recuperar el proceso {}", reservation.getReservationProcessId(), error);
                    unresolved++;
                }
            }
        }
        return new RecoveryReport(pending.size(), updated, unresolved);
    }

    private boolean reconcile(Reservation reservation, Optional<RemoteAppointment> remote) {
        Instant now = clock.instant();
        Optional<RecoveryAction> action = RecoveryAction.decide(reservation, remote, now, expirationGrace);
        if (action.isEmpty()) {
            return false;
        }
        boolean changed = reservationStateService.applyRecovery(reservation.getReservationProcessId(), action.orElseThrow(), now);
        if (changed) {
            LOG.info(
                "Proceso {} recuperado: {} -> {}",
                reservation.getReservationProcessId(),
                reservation.getStatus(),
                action.orElseThrow().getTarget()
            );
        }
        return changed;
    }
}
