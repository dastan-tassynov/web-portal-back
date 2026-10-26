package com.centernit.webportal.repository;
import com.centernit.webportal.model.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long>{
    Optional<Subject> findByTitle(String title);
    List<Subject> findByLanguage(String language);

    List<Subject> findByProgramCode(String programCode);

    List<Subject> findByProgramCodeAndLanguage(String programCode, String language);

    Optional<Subject> findByIdAndLanguage(Long id, String language);
}
