package com.centernit.webportal.repository;

import com.centernit.webportal.model.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    List<Lesson> findBySubjectIdOrderByStepOrderAsc(Long subjectId);

    long countBySubjectId(Long subjectId);

    @Query("select coalesce(max(l.stepOrder), 0) from Lesson l where l.subject.id = :subjectId")
    int findMaxStepOrder(@Param("subjectId") Long subjectId);
}
