package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.mapper;

import ar.edu.um.turnos.reservas.reservation.domain.model.PatientIdentity;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.entity.PatientIdentityEntity;
import org.springframework.stereotype.Component;

@Component
public class PatientIdentityMapper {

    public PatientIdentityEntity toEntity(PatientIdentity identity) {
        if (identity == null) {
            return null;
        }
        return PatientIdentityEntity.builder()
            .userLogin(identity.getUserLogin())
            .externalPatientId(identity.getExternalPatientId())
            .createdAt(identity.getCreatedAt())
            .build();
    }

    public PatientIdentity toDomainModel(PatientIdentityEntity entity) {
        if (entity == null) {
            return null;
        }
        return PatientIdentity.builder()
            .userLogin(entity.getUserLogin())
            .externalPatientId(entity.getExternalPatientId())
            .createdAt(entity.getCreatedAt())
            .build();
    }
}
