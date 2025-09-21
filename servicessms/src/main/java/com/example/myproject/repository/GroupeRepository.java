package com.example.myproject.repository;

import com.example.myproject.domain.Groupe;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Groupe entity.
 */
@SuppressWarnings("unused")
@Repository
public interface GroupeRepository extends JpaRepository<Groupe, Long> {
    Optional<Groupe> findByGrotitre(String nom);
    Page<Groupe> findByGrotitreContainingIgnoreCase(String searchTerm, Pageable pageable);

    @Query("SELECT g FROM Groupe g WHERE g.user_id = :userLogin")
    Page<Groupe> findByUserLogin(@Param("userLogin") String userLogin, Pageable pageable);

    @Query("SELECT g FROM Groupe g WHERE LOWER(g.grotitre) LIKE LOWER(CONCAT('%', :searchTerm, '%')) AND g.user_id = :userLogin")
    Page<Groupe> findByGrotitreContainingIgnoreCaseAndUserLogin(
        @Param("searchTerm") String searchTerm,
        @Param("userLogin") String userLogin,
        Pageable pageable
    );
}
