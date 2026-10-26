package com.centernit.webportal.repository;

import com.centernit.webportal.model.QuizQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface QuizQuestionRepository extends JpaRepository<QuizQuestion, Long>{
    // Выборка N случайных вопросов по ID предмета
    @Query(value = "SELECT * FROM portal_quiz_questions WHERE subject_id = :subjectId ORDER BY RANDOM() LIMIT :limit", nativeQuery = true)
    List<QuizQuestion> findRandomQuestionsBySubject(@Param("subjectId") Long subjectId, @Param("limit") int limit);
}
