package com.centernit.webportal.repository;

import com.centernit.webportal.model.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    List<Subject> findByLanguageIgnoreCaseOrderByIdAsc(String language);

    List<Subject> findAllByOrderByProgramCodeAscIdAsc();

    boolean existsByTitle(String title);

    long countByDirectionId(Long directionId);
}
