package com.centernit.webportal.repository;

import com.centernit.webportal.model.QuizAnswerTranslation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface QuizAnswerTranslationRepository extends JpaRepository<QuizAnswerTranslation, Long> {
    List<QuizAnswerTranslation> findByAnswerIdInAndLanguageIgnoreCase(Collection<Long> answerIds, String language);
}
