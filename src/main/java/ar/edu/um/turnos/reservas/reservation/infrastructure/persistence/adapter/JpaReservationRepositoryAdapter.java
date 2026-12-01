package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.adapter;

import ar.edu.um.turnos.reservas.reservation.domain.model.Reservation;
import ar.edu.um.turnos.reservas.reservation.domain.model.ReservationStatus;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageRequest;
import ar.edu.um.turnos.reservas.reservation.domain.model.page.PageResult;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.ReservationRepository;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.entity.ReservationEntity;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.mapper.ReservationMapper;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository.JpaReservationRepository;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaReservationRepositoryAdapter implements ReservationRepository {

    private final JpaReservationRepository jpaRepository;
    private final ReservationMapper mapper;

    @Override
    public Reservation save(Reservation reservation) {
        return mapper.toDomainModel(jpaRepository.save(mapper.toEntity(reservation)));
    }

    @Override
    public Optional<Reservation> findByReservationProcessId(String reservationProcessId) {
        return jpaRepository.findById(reservationProcessId).map(mapper::toDomainModel);
    }

    @Override
    public Optional<Reservation> findByReservationProcessIdForUpdate(String reservationProcessId) {
        return jpaRepository.findByIdForUpdate(reservationProcessId).map(mapper::toDomainModel);
    }

    @Override
    public PageResult<Reservation> findByUserLogin(String userLogin, PageRequest pageRequest) {
        // PageRequest de Spring, distinto del PageRequest del dominio
        Pageable pageable = org.springframework.data.domain.PageRequest.of(
            pageRequest.getPage(),
            pageRequest.getSize(),
            Sort.by(Sort.Order.desc("date"), Sort.Order.desc("startTime"))
        );
        Page<ReservationEntity> page = jpaRepository.findByUserLogin(userLogin, pageable);
        return PageResult.<Reservation>builder()
            .content(page.getContent().stream().map(mapper::toDomainModel).toList())
            .totalElements(page.getTotalElements())
            .page(pageRequest.getPage())
            .size(pageRequest.getSize())
            .build();
    }

    @Override
    public List<Reservation> findUnfinished() {
        // Se calcula desde el enum: si manana se agrega un estado intermedio, entra solo.
        List<ReservationStatus> unfinished = Arrays.stream(ReservationStatus.values())
            .filter(status -> !status.isProcessFinished())
            .toList();
        return jpaRepository.findByStatusIn(unfinished).stream().map(mapper::toDomainModel).toList();
    }
}
