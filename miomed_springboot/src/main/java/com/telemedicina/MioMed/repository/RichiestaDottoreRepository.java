package com.telemedicina.MioMed.repository;

import com.telemedicina.MioMed.model.RichiestaDottore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RichiestaDottoreRepository extends JpaRepository<RichiestaDottore, Long> {
    List<RichiestaDottore> findByStatus(RichiestaDottore.RequestStatus status);
    RichiestaDottore getByEmail(String email);
}
