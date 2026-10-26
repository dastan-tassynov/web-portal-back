package com.centernit.webportal.repository;

import com.centernit.webportal.model.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface CertificateRepository extends JpaRepository<Certificate, Long>{
    Optional<Certificate> findByUserIdAndSubjectId(Long userId, Long subjectId);
    Optional<Certificate> findByUuid(String uuid);
}
