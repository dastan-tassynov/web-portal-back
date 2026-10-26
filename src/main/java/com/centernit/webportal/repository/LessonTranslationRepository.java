package com.centernit.webportal.repository;

import com.centernit.webportal.model.LessonTranslation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LessonTranslationRepository extends JpaRepository<LessonTranslation, Long> {
    Optional<LessonTranslation> findByLessonIdAndLanguage(Long lessonId, String language);
    List<LessonTranslation> findByLessonId(Long lessonId);
    boolean existsByLessonIdAndLanguage(Long lessonId, String language);
}
