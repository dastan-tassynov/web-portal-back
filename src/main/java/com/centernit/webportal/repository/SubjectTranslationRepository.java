package com.centernit.webportal.repository;

import com.centernit.webportal.model.SubjectTranslation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SubjectTranslationRepository extends JpaRepository<SubjectTranslation, Long> {
    Optional<SubjectTranslation> findBySubjectIdAndLanguageIgnoreCase(Long subjectId, String language);

    List<SubjectTranslation> findBySubjectIdInAndLanguageIgnoreCase(Collection<Long> subjectIds, String language);

    List<SubjectTranslation> findBySubjectIdIn(Collection<Long> subjectIds);
}
