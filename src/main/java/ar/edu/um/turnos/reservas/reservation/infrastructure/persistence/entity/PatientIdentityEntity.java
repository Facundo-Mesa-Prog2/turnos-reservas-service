package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.Persistable;

/**
 * La clave es el login, asignado por nosotros. Por eso implementa Persistable:
 * sin esto, Spring Data veria un id cargado y haria un merge (UPDATE) en lugar de un INSERT,
 * y un pedido simultaneo podria pisar el externalPatientId ya guardado.
 */
@Getter
@Setter
@Entity
@Table(name = "patient_identity")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientIdentityEntity implements Persistable<String> {

    @Id
    @Column(name = "user_login", length = 50)
    private String userLogin;

    @Column(name = "external_patient_id", nullable = false, unique = true, length = 36)
    private String externalPatientId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Transient
    @Builder.Default
    private boolean newEntity = true;

    @Override
    public String getId() {
        return userLogin;
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.newEntity = false;
    }
}
