package com.centernit.webportal.repository;

import com.centernit.webportal.model.UserCourseProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserCourseProgressRepository extends JpaRepository<UserCourseProgress, Long>{
    Optional<UserCourseProgress> findByUserIdAndSubjectId(Long userId, Long subjectId);
    List<UserCourseProgress> findAllBySubjectId(Long subjectId);
}
