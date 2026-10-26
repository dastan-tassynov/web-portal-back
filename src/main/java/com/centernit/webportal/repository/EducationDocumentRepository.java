package com.centernit.webportal.repository;

import com.centernit.webportal.model.EducationDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EducationDocumentRepository extends JpaRepository<EducationDocument, Long> {
    List<EducationDocument> findByUserIdOrderByUploadedAtAsc(Long userId);

    Optional<EducationDocument> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
