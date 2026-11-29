package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.adapter;

import ar.edu.um.turnos.reservas.reservation.domain.model.PatientIdentity;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.PatientIdentityRepository;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.mapper.PatientIdentityMapper;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository.JpaPatientIdentityRepository;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaPatientIdentityRepositoryAdapter implements PatientIdentityRepository {

    private final JpaPatientIdentityRepository jpaRepository;
    private final PatientIdentityMapper mapper;

    @Override
    public Optional<PatientIdentity> findByUserLogin(String userLogin) {
        return jpaRepository.findById(userLogin).map(mapper::toDomainModel);
    }

    @Override
    public PatientIdentity getOrCreate(String userLogin, Instant now) {
        return findByUserLogin(userLogin).orElseGet(() -> create(userLogin, now));
    }

    private PatientIdentity create(String userLogin, Instant now) {
        try {
            return mapper.toDomainModel(jpaRepository.saveAndFlush(mapper.toEntity(PatientIdentity.newFor(userLogin, now))));
        } catch (DataIntegrityViolationException alreadyCreated) {
            // Otro pedido simultaneo del mismo usuario la creo primero: gana la que quedo guardada.
            return findByUserLogin(userLogin).orElseThrow(() -> alreadyCreated);
        }
    }
}
