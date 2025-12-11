package com.telemedicina.MioMed.repository;

import com.telemedicina.MioMed.model.Visita;
import com.telemedicina.MioMed.model.StatoRichiesta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VisitaRepository extends JpaRepository<Visita, Long> {
    List<Visita> findByCodiceFiscaleAndStato(String codiceFiscale, StatoRichiesta stato);
    List<Visita> findByCodiceFiscaleAndDataRichiesta(String codiceFiscale, String data);
    List<Visita> findByCodiceFiscale(String codiceFiscale);
    List<Visita> findByDottoreEmail(String emailDottore);
    void deleteByCodiceFiscale(String codiceFiscale);
    void deleteByDottoreEmail(String dottoreEmail);
}