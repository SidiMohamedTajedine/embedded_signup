package com.example.myproject.repository;

import com.example.myproject.domain.Configuration;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConfigurationRepository extends JpaRepository<Configuration, Long> {
    boolean existsByUserLogin(String userLogin);
    Optional<Configuration> findOneByUserLogin(String userLogin);
}
