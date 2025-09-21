package com.example.myproject.repository;

import com.example.myproject.domain.Contact;
import com.example.myproject.domain.Groupe;
import com.example.myproject.domain.Groupedecontact;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Groupedecontact entity.
 */
@SuppressWarnings("unused")
@Repository
public interface GroupedecontactRepository extends JpaRepository<Groupedecontact, Long> {
    //List<Groupedecontact> findByGroupe(Groupe groupe);
    @Query(
        "SELECT gc.cgrgroupe FROM Groupedecontact gc " +
        "WHERE gc.contact.id = :contactId " +
        "AND (:search IS NULL OR LOWER(gc.cgrgroupe.grotitre) LIKE LOWER(concat('%', :search, '%')))"
    )
    Page<Groupe> findGroupesByContactIdAndSearch(@Param("contactId") Long contactId, @Param("search") String search, Pageable pageable);

    @Modifying
    @Query(value = "DELETE FROM groupedecontact", nativeQuery = true)
    void deleteAllGroupedecontacts();

    @Query(
        "SELECT gc.contact FROM Groupedecontact gc " +
        "WHERE gc.cgrgroupe.id = :groupeId " +
        "AND (:search IS NULL OR LOWER(gc.contact.connom) LIKE LOWER(CONCAT('%', :search, '%')) " +
        "     OR LOWER(gc.contact.conprenom) LIKE LOWER(CONCAT('%', :search, '%')))"
    )
    Page<Contact> findContactsByGroupeIdAndSearch(@Param("groupeId") Long groupeId, @Param("search") String search, Pageable pageable);

    @Query(
        value = "SELECT c.* FROM groupedecontact g " +
        "JOIN contact c ON c.id = g.contact_id " +
        "WHERE g.cgrgroupe_id = :groupeId " +
        "AND (:search IS NULL OR LOWER(c.connom::text) LIKE LOWER(CONCAT('%', :search, '%')) " +
        "     OR LOWER(c.conprenom::text) LIKE LOWER(CONCAT('%', :search, '%')))",
        nativeQuery = true
    )
    Page<Contact> findContactsByGroupeIdAndSearchNative(
        @Param("groupeId") Long groupeId,
        @Param("search") String search,
        Pageable pageable
    );

    @Query(
        value = "SELECT c.* FROM groupedecontact g " + "JOIN contact c ON c.id = g.contact_id " + "WHERE g.cgrgroupe_id = :groupeId",
        nativeQuery = true
    )
    List<Contact> findAllContactsByGroupeId(@Param("groupeId") Long groupeId);
}
