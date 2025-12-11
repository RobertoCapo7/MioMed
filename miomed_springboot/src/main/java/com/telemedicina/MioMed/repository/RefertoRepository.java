package com.telemedicina.MioMed.repository;

import com.telemedicina.MioMed.model.Referto; // SOLO questa entità
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RefertoRepository extends JpaRepository<Referto, Long> {
    List<Referto> findByCodiceFiscaleOrderByUploadDateDesc(String codiceFiscale);
    void deleteByCodiceFiscale(String codiceFiscale);
}