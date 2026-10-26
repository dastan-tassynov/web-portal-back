package com.centernit.webportal.repository;

import com.centernit.webportal.model.CourseAuthor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseAuthorRepository extends JpaRepository<CourseAuthor, Long> {
    List<CourseAuthor> findBySubjectIdOrderBySortOrderAscIdAsc(Long subjectId);

    void deleteBySubjectId(Long subjectId);
}
