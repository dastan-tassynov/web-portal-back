package com.centernit.webportal.repository;

import com.centernit.webportal.model.SubjectTranslation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectTranslationRepository extends JpaRepository<SubjectTranslation, Long> {
    Optional<SubjectTranslation> findBySubjectIdAndLanguage(Long subjectId, String language);
    SubjectTranslation findByLanguageAndSubjectId(String language, Long subjectId);
    List<SubjectTranslation> findBySubjectId(Long subjectId);
    boolean existsBySubjectIdAndLanguage(Long subjectId, String language);
}
