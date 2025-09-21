package com.example.myproject.repository;

import com.example.myproject.domain.Planabonnement;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Planabonnement entity.
 */
@SuppressWarnings("unused")
@Repository
public interface PlanabonnementRepository extends JpaRepository<Planabonnement, Long> {}
