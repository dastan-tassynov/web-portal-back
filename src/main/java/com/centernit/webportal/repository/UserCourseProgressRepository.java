package com.centernit.webportal.repository;

import com.centernit.webportal.model.UserCourseProgress;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserCourseProgressRepository extends JpaRepository<UserCourseProgress, Long> {
    Optional<UserCourseProgress> findByUserIdAndSubjectId(Long userId, Long subjectId);

    boolean existsByUserIdAndSubjectId(Long userId, Long subjectId);

    long countByIsCompletedTrue();

    List<UserCourseProgress> findByUserId(Long userId);

    @EntityGraph(attributePaths = "user")
    List<UserCourseProgress> findAllBySubjectIdOrderByIdAsc(Long subjectId);
}
