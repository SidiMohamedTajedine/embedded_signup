package com.example.myproject.repository;

import com.example.myproject.domain.Application; // Assurez-vous que ce chemin est correct
import com.example.myproject.domain.TokensApp;
import com.example.myproject.repository.ApplicationRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the TokensApp entity.
 */
@SuppressWarnings("unused")
@Repository
public interface TokensAppRepository extends JpaRepository<TokensApp, Integer> {
    Optional<TokensApp> findByApplication_IdAndToken(Integer id, String token);
    Optional<TokensApp> findByToken(String token);
    Optional<TokensApp> findByApplication(Application application);
}
