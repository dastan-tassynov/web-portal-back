package com.centernit.webportal.repository;

import com.centernit.webportal.model.UserCourseProgress;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserCourseProgressRepository extends JpaRepository<UserCourseProgress, Long> {
    Optional<UserCourseProgress> findByUserIdAndSubjectId(Long userId, Long subjectId);

    boolean existsByUserIdAndSubjectId(Long userId, Long subjectId);

    long countByIsCompletedTrue();

    List<UserCourseProgress> findByUserId(Long userId);

    /** Слушатели, у которых закончились попытки теста (курс не сдан). */
    @Query("select p from UserCourseProgress p join fetch p.user join fetch p.subject "
            + "where p.isCompleted = false and p.attemptsCount >= coalesce(p.attemptsAllowed, :max) "
            + "order by p.lastAttemptDate desc")
    List<UserCourseProgress> findQuizLocked(@Param("max") int defaultMaxAttempts);

    @EntityGraph(attributePaths = "user")
    List<UserCourseProgress> findAllBySubjectIdOrderByIdAsc(Long subjectId);
}
