package com.example.myproject.repository;

import com.example.myproject.domain.Abonnement;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Abonnement entity.
 */
@SuppressWarnings("unused")
@Repository
public interface AbonnementRepository extends JpaRepository<Abonnement, Long> {
    boolean existsByApplication_Id(Integer applicationId);
    Optional<Abonnement> findByApplication_Id(Integer applicationId);
    Optional<Abonnement> findByAboUser_Id(Integer userId);
}
