package com.telemedicina.MioMed.repository;

import com.telemedicina.MioMed.model.Dottore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DottoreRepository extends JpaRepository<Dottore, Long> {

    Optional<Dottore> getByEmail(String email);
    @Query("SELECT d FROM Dottore d WHERE " +
            "LOWER(d.nome) LIKE :keyword OR " +
            "LOWER(d.cognome) LIKE :keyword OR " +
            "LOWER(d.specializzazione) LIKE :keyword")
    List<Dottore> searchByKeyword(@Param("keyword") String keyword);
    void deleteByEmail(String email);
}
