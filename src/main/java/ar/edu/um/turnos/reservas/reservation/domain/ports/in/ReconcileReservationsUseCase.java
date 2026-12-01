package ar.edu.um.turnos.reservas.reservation.domain.ports.in;

import ar.edu.um.turnos.reservas.reservation.domain.model.RecoveryReport;

/** Recupera procesos de reserva interrumpidos comparandolos con lo que tiene la catedra (enunciado 8). */
public interface ReconcileReservationsUseCase {
    RecoveryReport reconcilePending();
}
