package com.example.myproject.repository;

import com.example.myproject.domain.ExtendedUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the ExtendedUser entity.
 */
@Repository
public interface ExtendedUserRepository extends JpaRepository<ExtendedUser, Integer> {
    Optional<ExtendedUser> findById(Long id);

    @Query("select extendedUser from ExtendedUser extendedUser where extendedUser.extuser.login = ?#{authentication.name}")
    List<ExtendedUser> findByExtuserIsCurrentUser();

    default Optional<ExtendedUser> findOneWithEagerRelationships(Integer id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<ExtendedUser> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<ExtendedUser> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select extendedUser from ExtendedUser extendedUser left join fetch extendedUser.extuser",
        countQuery = "select count(extendedUser) from ExtendedUser extendedUser"
    )
    Page<ExtendedUser> findAllWithToOneRelationships(Pageable pageable);

    @Query("select extendedUser from ExtendedUser extendedUser left join fetch extendedUser.extuser")
    List<ExtendedUser> findAllWithToOneRelationships();

    @Query("select extendedUser from ExtendedUser extendedUser left join fetch extendedUser.extuser where extendedUser.id =:id")
    Optional<ExtendedUser> findOneWithToOneRelationships(@Param("id") Integer id);

    @Query("SELECT e FROM ExtendedUser e WHERE e.extuser.login = :login")
    Page<ExtendedUser> findByUserLogin(@Param("login") String login, Pageable pageable);

    @Query("SELECT e FROM ExtendedUser e WHERE e.extuser.login = :login")
    Optional<ExtendedUser> findOneByUserLogin(@Param("login") String login);
}
