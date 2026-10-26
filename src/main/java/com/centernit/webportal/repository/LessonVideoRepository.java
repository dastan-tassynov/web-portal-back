package com.centernit.webportal.repository;

import com.centernit.webportal.model.LessonVideo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LessonVideoRepository extends JpaRepository<LessonVideo, Long> {
    Optional<LessonVideo> findByLessonId(Long lessonId);

    @Query("select v.lesson.id from LessonVideo v where v.lesson.id in :lessonIds")
    List<Long> findLessonIdsWithVideo(@Param("lessonIds") Collection<Long> lessonIds);
}
