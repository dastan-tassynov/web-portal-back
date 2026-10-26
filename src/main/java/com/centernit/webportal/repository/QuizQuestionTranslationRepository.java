package com.centernit.webportal.repository;

import com.centernit.webportal.model.QuizQuestionTranslation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizQuestionTranslationRepository extends JpaRepository<QuizQuestionTranslation, Long> {

    Optional<QuizQuestionTranslation> findByQuestionIdAndLanguage(Long questionId, String language);

    List<QuizQuestionTranslation> findByQuestionId(Long questionId);
}
