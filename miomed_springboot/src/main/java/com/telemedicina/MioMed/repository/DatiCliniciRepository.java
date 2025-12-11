package com.telemedicina.MioMed.repository;

import com.telemedicina.MioMed.model.DatiClinici;
import org.springframework.data.jpa.repository.JpaRepository;


public interface DatiCliniciRepository extends JpaRepository<DatiClinici, String> {
    DatiClinici findByCodiceFiscale(String codiceFiscale);
    void deleteByCodiceFiscale(String codiceFiscale);
}