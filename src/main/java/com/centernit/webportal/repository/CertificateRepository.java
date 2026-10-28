package com.centernit.webportal.repository;

import com.centernit.webportal.model.Certificate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByUserIdAndSubjectId(Long userId, Long subjectId);

    boolean existsByUserId(Long userId);

    @EntityGraph(attributePaths = {"user", "subject"})
    Optional<Certificate> findByUuid(String uuid);
}
