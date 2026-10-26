package com.centernit.webportal.repository;

import com.centernit.webportal.model.LessonTranslation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LessonTranslationRepository extends JpaRepository<LessonTranslation, Long> {
    Optional<LessonTranslation> findByLessonIdAndLanguageIgnoreCase(Long lessonId, String language);

    List<LessonTranslation> findByLessonIdInAndLanguageIgnoreCase(Collection<Long> lessonIds, String language);

    void deleteByLessonId(Long lessonId);
}
