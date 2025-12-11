package com.telemedicina.MioMed.repository;

import com.telemedicina.MioMed.model.PazienteDottore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PazienteDottoreRepository extends JpaRepository<PazienteDottore, Long> {
    boolean existsByDottoreEmailAndCodiceFiscalePaziente(String dottoreEmail, String cf);
    List<PazienteDottore> findByDottoreEmail(String dottoreEmail);
    void deleteByCodiceFiscalePaziente(String codiceFiscalePaziente);
    void deleteByDottoreEmail(String dottoreEmail);
}