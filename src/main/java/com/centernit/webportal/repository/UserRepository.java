package com.centernit.webportal.repository;

import com.centernit.webportal.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByIin(String iin);

    Optional<User> findByUsernameIgnoreCase(String username);
}
