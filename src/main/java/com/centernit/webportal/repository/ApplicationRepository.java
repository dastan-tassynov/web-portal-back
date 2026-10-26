package com.centernit.webportal.repository;

import com.centernit.webportal.model.Application;
import com.centernit.webportal.model.ApplicationStatus;
import com.centernit.webportal.model.ApplicationType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByUserIdAndTypeAndStatus(Long userId, ApplicationType type, ApplicationStatus status);

    @EntityGraph(attributePaths = "user")
    List<Application> findByTypeOrderByCreatedAtDesc(ApplicationType type);
}
