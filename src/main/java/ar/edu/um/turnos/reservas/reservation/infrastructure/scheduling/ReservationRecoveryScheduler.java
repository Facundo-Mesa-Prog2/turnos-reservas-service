package ar.edu.um.turnos.reservas.reservation.infrastructure.scheduling;

import ar.edu.um.turnos.reservas.reservation.domain.model.RecoveryReport;
import ar.edu.um.turnos.reservas.reservation.domain.ports.in.ReconcileReservationsUseCase;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Adaptador de entrada, como el listener de Kafka: el que dispara el caso de uso es el reloj.
 * La primera pasada corre poco despues del arranque (recupera lo que quedo pendiente al reiniciar)
 * y despues se repite. fixedDelay cuenta desde que termina la pasada anterior, asi que nunca se
 * superponen dos.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "reservas.recovery", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReservationRecoveryScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(ReservationRecoveryScheduler.class);

    private final ReconcileReservationsUseCase reconcileReservationsUseCase;

    @Scheduled(initialDelayString = "${reservas.recovery.initial-delay:PT15S}", fixedDelayString = "${reservas.recovery.interval:PT2M}")
    public void recover() {
        try {
            RecoveryReport report = reconcileReservationsUseCase.reconcilePending();
            if (report.getChecked() > 0) {
                LOG.info(
                    "Recuperacion: {} procesos revisados, {} actualizados, {} sin resolver",
                    report.getChecked(),
                    report.getUpdated(),
                    report.getUnresolved()
                );
            }
        } catch (RuntimeException error) {
            // Si la excepcion escapara, Spring la loguea igual, pero asi queda claro de donde viene.
            LOG.error("La recuperacion de reservas fallo, se reintenta en la proxima pasada", error);
        }
    }
}
