package com.centernit.webportal.repository;

import com.centernit.webportal.model.LessonVideo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface LessonVideoRepository extends JpaRepository<LessonVideo, Long>{
    // Найти видео по ID урока
    Optional<LessonVideo> findByLessonId(Long lessonId);
}
