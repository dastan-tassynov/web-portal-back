package com.centernit.webportal.repository;

import com.centernit.webportal.model.QuizQuestionTranslation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface QuizQuestionTranslationRepository extends JpaRepository<QuizQuestionTranslation, Long> {
    List<QuizQuestionTranslation> findByQuestionIdInAndLanguageIgnoreCase(Collection<Long> questionIds, String language);
}
