package ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.um.turnos.reservas.IntegrationTest;
import ar.edu.um.turnos.reservas.reservation.domain.model.PatientIdentity;
import ar.edu.um.turnos.reservas.reservation.domain.ports.out.PatientIdentityRepository;
import ar.edu.um.turnos.reservas.reservation.infrastructure.persistence.repository.JpaPatientIdentityRepository;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class JpaPatientIdentityRepositoryAdapterIT {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Autowired
    private PatientIdentityRepository repository;

    @Autowired
    private JpaPatientIdentityRepository jpaRepository;

    @AfterEach
    void cleanUp() {
        jpaRepository.deleteAll();
    }

    @Test
    void createsIdentityOnFirstUse() {
        assertThat(repository.findByUserLogin("ana")).isEmpty();

        PatientIdentity identity = repository.getOrCreate("ana", NOW);

        assertThat(identity.getUserLogin()).isEqualTo("ana");
        assertThat(identity.getExternalPatientId()).hasSize(36);
        assertThat(repository.findByUserLogin("ana")).isPresent();
    }

    @Test
    void sameUserAlwaysGetsTheSameIdentity() {
        PatientIdentity first = repository.getOrCreate("ana", NOW);
        PatientIdentity second = repository.getOrCreate("ana", NOW.plusSeconds(60));

        assertThat(second.getExternalPatientId()).isEqualTo(first.getExternalPatientId());
        assertThat(jpaRepository.count()).isEqualTo(1);
    }

    @Test
    void differentUsersGetDifferentIdentities() {
        PatientIdentity ana = repository.getOrCreate("ana", NOW);
        PatientIdentity juan = repository.getOrCreate("juan", NOW);

        assertThat(ana.getExternalPatientId()).isNotEqualTo(juan.getExternalPatientId());
    }

    @Test
    void identityDoesNotRevealTheLogin() {
        PatientIdentity identity = repository.getOrCreate("ana", NOW);

        assertThat(identity.getExternalPatientId()).doesNotContain("ana");
    }
}
