package ar.edu.um.turnos.reservas.reservation.application.usecases;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationAccessDeniedException;
import ar.edu.um.turnos.reservas.reservation.application.exception.ReservationNotFoundException;
import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetReservationUseCaseImplTest {

    @Mock
    private ReservationRepository reservationRepository;

    @InjectMocks
    private GetReservationUseCaseImpl useCase;

    private final Reservation anasReservation = Reservation.builder()
        .reservationProcessId("process-1")
        .userLogin("ana")
        .status(ReservationStatus.WAITING_FOR_PHONE)
        .build();

    @Test
    void ownerSeesTheCurrentStatus() {
        when(reservationRepository.findByReservationProcessId("process-1")).thenReturn(Optional.of(anasReservation));

        assertThat(useCase.getReservation("process-1", "ana").getStatus()).isEqualTo(ReservationStatus.WAITING_FOR_PHONE);
    }

    @Test
    void anotherUserIsForbidden() {
        when(reservationRepository.findByReservationProcessId("process-1")).thenReturn(Optional.of(anasReservation));

        assertThatThrownBy(() -> useCase.getReservation("process-1", "juan")).isInstanceOf(ReservationAccessDeniedException.class);
    }

    @Test
    void unknownProcessIsNotFound() {
        when(reservationRepository.findByReservationProcessId("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.getReservation("nope", "ana")).isInstanceOf(ReservationNotFoundException.class);
    }
}
