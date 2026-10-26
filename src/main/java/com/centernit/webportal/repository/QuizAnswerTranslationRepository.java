package com.centernit.webportal.repository;

import com.centernit.webportal.model.QuizAnswerTranslation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizAnswerTranslationRepository extends JpaRepository<QuizAnswerTranslation, Long> {

    Optional<QuizAnswerTranslation> findByAnswerIdAndLanguage(Long answerId, String language);
    List<QuizAnswerTranslation> findByAnswerId(Long answerId);
}
