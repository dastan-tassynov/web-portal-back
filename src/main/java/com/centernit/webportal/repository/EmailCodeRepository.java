package com.centernit.webportal.repository;

import com.centernit.webportal.model.EmailCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmailCodeRepository extends JpaRepository<EmailCode, Long> {
    Optional<EmailCode> findByUserId(Long userId);
}
