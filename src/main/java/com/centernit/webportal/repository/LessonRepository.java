package com.centernit.webportal.repository;
import com.centernit.webportal.model.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Long> {
    // Получить все уроки конкретного предмета, отсортированные по порядку прохождения
    List<Lesson> findBySubjectIdOrderByStepOrderAsc(Long subjectId);

}
