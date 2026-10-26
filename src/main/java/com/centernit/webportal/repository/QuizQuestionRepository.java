package com.centernit.webportal.repository;

import com.centernit.webportal.model.QuizQuestion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface QuizQuestionRepository extends JpaRepository<QuizQuestion, Long> {

    /**
     * ID случайных вопросов курса. Берём только ID — сами вопросы грузим одним запросом.
     * Тип Number: Hibernate возвращает bigint из нативного запроса как BigInteger.
     */
    @Query(value = "SELECT id FROM portal_quiz_questions WHERE subject_id = :subjectId ORDER BY RANDOM() LIMIT :limit",
            nativeQuery = true)
    List<Number> findRandomIdsBySubject(@Param("subjectId") Long subjectId, @Param("limit") int limit);

    @EntityGraph(attributePaths = "answers")
    List<QuizQuestion> findByIdIn(Collection<Long> ids);
}
