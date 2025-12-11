package com.telemedicina.MioMed.repository;

import com.telemedicina.MioMed.model.Paziente;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PazienteRepository extends JpaRepository<Paziente, String> {
    Optional<Paziente> findByKeycloakId(String keycloakId);
    Optional<Paziente> findByEmail(String email);
    Optional<Paziente> findByCodiceFiscale(String codiceFiscale);
}