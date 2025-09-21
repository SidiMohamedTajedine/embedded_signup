package com.example.myproject.repository;

import com.example.myproject.domain.Contact;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Contact entity.
 */
@SuppressWarnings("unused")
@Repository
public interface ContactRepository extends JpaRepository<Contact, Long> {
    boolean existsBycontelephone(String contelephone);
    List<Contact> findBycontelephone(String contelephone);
    List<Contact> findByStatuttraitement(Integer statutTraitement);
    Optional<Contact> findByContelephone(String contelephone);

    @Query("SELECT c FROM Contact c WHERE c.progressId = :progressId ORDER BY c.id DESC LIMIT :limit")
    List<Contact> findByProgressIdOrderByIdDesc(@Param("progressId") String progressId, @Param("limit") int limit);

    @Modifying
    @Query(value = "DELETE FROM contact", nativeQuery = true)
    void deleteAllContacts();

    boolean existsByProgressId(@Param("progressId") String progressId);

    @Query(
        "SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM Contact c WHERE c.contelephone = :contelephone AND c.user_login = :userLogin"
    )
    boolean existsByContelephoneAndUserLogin(@Param("contelephone") String contelephone, @Param("userLogin") String userLogin);

    @Query("SELECT c.contelephone FROM Contact c WHERE c.user_login = :userLogin")
    Set<String> findAllPhoneNumbersByUserLogin(@Param("userLogin") String userLogin);

    List<Contact> findByGroupeId(Long groupeId);
    Page<Contact> findByProgressId(String progressId, Pageable pageable);

    @Query(
        "SELECT c FROM Contact c " +
        "WHERE LOWER(c.connom) LIKE LOWER(CONCAT('%', :searchTerm, '%')) " +
        "   OR LOWER(c.conprenom) LIKE LOWER(CONCAT('%', :searchTerm, '%')) " +
        "   OR LOWER(c.contelephone) LIKE LOWER(CONCAT('%', :searchTerm, '%'))"
    )
    Page<Contact> searchContacts(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Récupérer les contacts appartenant à l'utilisateur connecté
    @Query("SELECT c FROM Contact c WHERE c.user_login = :userLogin")
    Page<Contact> findByUserLogin(@Param("userLogin") String userLogin, Pageable pageable);

    // Recherche avec filtrage par userLogin
    @Query(
        "SELECT c FROM Contact c " +
        "WHERE c.user_login = :userLogin " +
        "  AND (LOWER(c.conprenom) LIKE LOWER(CONCAT('%', :searchTerm, '%')) " +
        "       OR LOWER(c.conprenom) LIKE LOWER(CONCAT('%', :searchTerm, '%')) " +
        "       OR LOWER(c.contelephone) LIKE LOWER(CONCAT('%', :searchTerm, '%')))"
    )
    Page<Contact> findByUserLoginAndSearch(@Param("userLogin") String userLogin, @Param("searchTerm") String searchTerm, Pageable pageable);
    //List<Contact> findByGroupeId(Long groupeId);

    // List<Contact> findByStatuttraitement(int statuttraitement);

}
